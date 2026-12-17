package com.denmentor;

import com.denmentor.entity.Subscription;
import com.denmentor.repository.SubscriptionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DenMentorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Test
    void fullMultiTenantClinicalAndBillingFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // 1. Register Doctor A (Arjun Dental Care)
        MvcResult docARes = mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dr. Arjun " + suffix,
                                "email", "arjun." + suffix + "@clinic.com",
                                "phone", "9876543210",
                                "password", "SecurePass123!",
                                "organizationName", "Arjun Dental Care " + suffix,
                                "mainBranchName", "Coimbatore Main",
                                "mainBranchAddress", "RS Puram, Coimbatore"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode docAData = objectMapper.readTree(docARes.getResponse().getContentAsString()).get("data");
        String docAToken = docAData.get("accessToken").asText();
        UUID orgAId = UUID.fromString(docAData.get("user").get("organizationId").asText());
        String clinicCodeA = docAData.get("user").get("clinicCode").asText();
        UUID branchA1Id = UUID.fromString(docAData.get("user").get("accessibleBranches").get(0).get("id").asText());

        // 2. Register Doctor B (Meera Dental)
        MvcResult docBRes = mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dr. Meera " + suffix,
                                "email", "meera." + suffix + "@clinic.com",
                                "phone", "9876500000",
                                "password", "SecurePass123!",
                                "organizationName", "Meera Dental " + suffix,
                                "mainBranchName", "Chennai Main",
                                "mainBranchAddress", "Adyar, Chennai"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String docBToken = objectMapper.readTree(docBRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        // 3. Before purchasing subscription, operational mutations must return 402 Payment Required
        mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "primaryBranchId", branchA1Id,
                                "fullName", "Blocked Patient",
                                "phone", "9999988888"
                        ))))
                .andExpect(status().isPaymentRequired());

        // 4. Fetch Professional Plan & Checkout + HMAC Verification
        MvcResult plansRes = mockMvc.perform(get("/api/v1/public/plans"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode plans = objectMapper.readTree(plansRes.getResponse().getContentAsString()).get("data");
        UUID proPlanId = null;
        for (JsonNode p : plans) {
            if ("PROFESSIONAL".equals(p.get("code").asText())) {
                proPlanId = UUID.fromString(p.get("id").asText());
            }
        }
        assertThat(proPlanId).isNotNull();

        MvcResult orderRes = mockMvc.perform(post("/api/v1/subscriptions/checkout/order")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planId", proPlanId,
                                "billingCycle", "MONTHLY"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode orderData = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("data");
        String rzOrderId = orderData.get("razorpayOrderId").asText();
        String rzPayId = orderData.get("testPaymentIdHint").asText();
        String rzSig = orderData.get("testSignatureHint").asText();

        // Tampered signature must fail
        mockMvc.perform(post("/api/v1/subscriptions/checkout/verify")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "razorpayOrderId", rzOrderId,
                                "razorpayPaymentId", rzPayId,
                                "razorpaySignature", "tampered_sig"
                        ))))
                .andExpect(status().isBadRequest());

        // Valid signature activates subscription & generates invoice
        // Re-create order since previous attempt marked payment FAILED
        MvcResult order2Res = mockMvc.perform(post("/api/v1/subscriptions/checkout/order")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planId", proPlanId,
                                "billingCycle", "MONTHLY"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode order2Data = objectMapper.readTree(order2Res.getResponse().getContentAsString()).get("data");
        mockMvc.perform(post("/api/v1/subscriptions/checkout/verify")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "razorpayOrderId", order2Data.get("razorpayOrderId").asText(),
                                "razorpayPaymentId", order2Data.get("testPaymentIdHint").asText(),
                                "razorpaySignature", order2Data.get("testSignatureHint").asText()
                        ))))
                .andExpect(status().isOk());

        // 5. Doctor A adds a second branch (Chennai Branch)
        MvcResult branch2Res = mockMvc.perform(post("/api/v1/branches")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Chennai Branch",
                                "address", "T Nagar, Chennai",
                                "city", "Chennai",
                                "phone", "9876543211"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID branchA2Id = UUID.fromString(objectMapper.readTree(branch2Res.getResponse().getContentAsString())
                .get("data").get("id").asText());

        // 6. Doctor A registers Patient 1
        MvcResult patRes = mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "primaryBranchId", branchA1Id,
                                "fullName", "Karthik S",
                                "phone", "9111222333",
                                "age", 29,
                                "gender", "MALE"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID patient1Id = UUID.fromString(objectMapper.readTree(patRes.getResponse().getContentAsString())
                .get("data").get("id").asText());

        // Cross-tenant isolation: Doctor B CANNOT view Patient 1 of Doctor A
        mockMvc.perform(get("/api/v1/patients/" + patient1Id + "/profile")
                        .header("Authorization", "Bearer " + docBToken))
                .andExpect(status().isNotFound());

        // 7. Appointment Booking & Double Booking Prevention
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchA1Id,
                                "patientId", patient1Id,
                                "serviceName", "Root Canal Treatment",
                                "appointmentDate", tomorrow.toString(),
                                "startTime", "10:00:00",
                                "endTime", "10:45:00"
                        ))))
                .andExpect(status().isCreated());

        // Overlapping appointment (10:15 - 10:45) for the same doctor must be rejected with 409 Conflict!
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchA2Id,
                                "patientId", patient1Id,
                                "serviceName", "Consultation",
                                "appointmentDate", tomorrow.toString(),
                                "startTime", "10:15:00",
                                "endTime", "10:45:00"
                        ))))
                .andExpect(status().isConflict());

        // 8. Prescription creation & PDF generation
        MvcResult rxRes = mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchA1Id,
                                "patientId", patient1Id,
                                "diagnosis", "Acute Pulpitis",
                                "items", new Object[]{
                                        Map.of(
                                                "medicineName", "Amoxicillin 500mg",
                                                "dosage", "500mg",
                                                "frequency", "1-0-1",
                                                "duration", "5 days",
                                                "instructions", "After meals"
                                        )
                                }
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID rxId = UUID.fromString(objectMapper.readTree(rxRes.getResponse().getContentAsString())
                .get("data").get("id").asText());

        byte[] pdfBytes = mockMvc.perform(get("/api/v1/prescriptions/" + rxId + "/pdf")
                        .header("Authorization", "Bearer " + docAToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(500);

        // 9. Patient Mobile Registration + Clinic Code Link + Patient Isolation
        MvcResult patUserRes = mockMvc.perform(post("/api/v1/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Karthik S",
                                "email", "karthik." + suffix + "@patient.com",
                                "phone", "9111222333",
                                "password", "Patient123!",
                                "clinicCode", clinicCodeA
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String patientToken = objectMapper.readTree(patUserRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        // Patient can view their own prescriptions & download PDF
        MvcResult patRxRes = mockMvc.perform(get("/api/v1/patient/prescriptions")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(patRxRes.getResponse().getContentAsString()).get("data").size()).isEqualTo(1);

        // Patient CANNOT access doctor endpoints or admin endpoints
        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + docAToken))
                .andExpect(status().isForbidden());

        // 10. Super Admin login & verify overview
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@denmentor.com",
                                "password", "ChangeMeSuperAdmin!123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Super Admin must NOT automatically access doctor's private patient clinical endpoints
        mockMvc.perform(get("/api/v1/patients/" + patient1Id + "/profile")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // 11. Subscription expiry preserves data but blocks operational mutations
        Subscription sub = subscriptionRepository
                .findFirstByOrganization_IdAndStatusOrderByExpiryDateDesc(orgAId, "ACTIVE")
                .orElseThrow();
        sub.setExpiryDate(Instant.now().minus(1, ChronoUnit.DAYS));
        subscriptionRepository.save(sub);

        mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + docAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "primaryBranchId", branchA1Id,
                                "fullName", "Expired Sub Patient",
                                "phone", "9888877777"
                        ))))
                .andExpect(status().isPaymentRequired());

        // Existing patient records remain safely readable!
        mockMvc.perform(get("/api/v1/patients/" + patient1Id + "/profile")
                        .header("Authorization", "Bearer " + docAToken))
                .andExpect(status().isOk());
    }

    @Test
    void staffPermissionsDocumentsChatAndAdminSuspensionTest() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // Register Doctor + Activate Enterprise Plan
        MvcResult docRes = mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dr. Kavya " + suffix,
                                "email", "kavya." + suffix + "@clinic.com",
                                "phone", "9876511111",
                                "password", "SecurePass123!",
                                "organizationName", "Kavya Dental " + suffix,
                                "mainBranchName", "Main Branch",
                                "mainBranchAddress", "Race Course, Coimbatore"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode docData = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("data");
        String docToken = docData.get("accessToken").asText();
        UUID doctorUserId = UUID.fromString(docData.get("user").get("id").asText());
        UUID branch1Id = UUID.fromString(docData.get("user").get("accessibleBranches").get(0).get("id").asText());
        String clinicCode = docData.get("user").get("clinicCode").asText();

        // Activate Enterprise plan
        JsonNode plans = objectMapper.readTree(
                mockMvc.perform(get("/api/v1/public/plans")).andReturn().getResponse().getContentAsString()).get("data");
        UUID entPlanId = null;
        for (JsonNode p : plans) {
            if ("ENTERPRISE".equals(p.get("code").asText())) entPlanId = UUID.fromString(p.get("id").asText());
        }
        JsonNode orderData = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/subscriptions/checkout/order")
                                .header("Authorization", "Bearer " + docToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("planId", entPlanId, "billingCycle", "YEARLY"))))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()).get("data");

        mockMvc.perform(post("/api/v1/subscriptions/checkout/verify")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "razorpayOrderId", orderData.get("razorpayOrderId").asText(),
                                "razorpayPaymentId", orderData.get("testPaymentIdHint").asText(),
                                "razorpaySignature", orderData.get("testSignatureHint").asText()
                        ))))
                .andExpect(status().isOk());

        // Create second branch
        UUID branch2Id = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/branches")
                                .header("Authorization", "Bearer " + docToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "name", "Tiruppur Branch",
                                        "address", "Avinashi Rd",
                                        "phone", "9876522222"
                                ))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        // Create Branch Staff assigned ONLY to branch1 with PATIENT_REGISTER permission
        mockMvc.perform(post("/api/v1/staff")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branch1Id,
                                "fullName", "Receptionist Divya",
                                "email", "divya." + suffix + "@clinic.com",
                                "password", "StaffPass123!",
                                "designation", "Front Desk",
                                "permissions", new String[]{"PATIENT_REGISTER"}
                        ))))
                .andExpect(status().isCreated());

        String staffToken = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "email", "divya." + suffix + "@clinic.com",
                                        "password", "StaffPass123!"
                                ))))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()).get("data").get("accessToken").asText();

        // Staff CAN register patient in branch1, CANNOT register in branch2 or book appointments without APPOINTMENT_MANAGE
        UUID patId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/patients")
                                .header("Authorization", "Bearer " + staffToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "primaryBranchId", branch1Id,
                                        "fullName", "Patient One",
                                        "phone", "9000011111"
                                ))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "primaryBranchId", branch2Id,
                                "fullName", "Blocked Branch Patient",
                                "phone", "9000022222"
                        ))))
                .andExpect(status().isForbidden());

        // Patient links via clinic code & starts chat
        String patToken = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/auth/register/patient")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "fullName", "Patient One",
                                        "email", "pat1." + suffix + "@mail.com",
                                        "phone", "9000011111",
                                        "password", "Pass1234!",
                                        "clinicCode", clinicCode
                                ))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString()).get("data").get("accessToken").asText();

        UUID convId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/chat/conversations/with-patient/" + patId)
                                .header("Authorization", "Bearer " + docToken))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        mockMvc.perform(post("/api/v1/chat/messages")
                        .header("Authorization", "Bearer " + patToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "conversationId", convId,
                                "content", "Hello Doctor, confirming tomorrow visit"
                        ))))
                .andExpect(status().isOk());

        // Private X-Ray upload (doctor-only vs shared)
        org.springframework.mock.web.MockMultipartFile pngFile = new org.springframework.mock.web.MockMultipartFile(
                "file", "xray.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        UUID privateXrayId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(multipart("/api/v1/patients/" + patId + "/xrays")
                                .file(pngFile)
                                .param("branchId", branch1Id.toString())
                                .param("xrayType", "IOPA")
                                .param("title", "Internal XRay")
                                .param("sharedWithPatient", "false")
                                .header("Authorization", "Bearer " + docToken))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        // Patient cannot download unshared X-ray
        mockMvc.perform(get("/api/v1/patient/xrays/" + privateXrayId + "/download")
                        .header("Authorization", "Bearer " + patToken))
                .andExpect(status().isNotFound());

        // Doctor can download private X-ray
        mockMvc.perform(get("/api/v1/xrays/" + privateXrayId + "/download")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk());

        // Super Admin suspends doctor -> login must fail with 403
        String adminToken = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "email", "admin@denmentor.com",
                                        "password", "ChangeMeSuperAdmin!123"
                                ))))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()).get("data").get("accessToken").asText();

        mockMvc.perform(patch("/api/v1/admin/doctors/" + doctorUserId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SUSPENDED"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "kavya." + suffix + "@clinic.com",
                                "password", "SecurePass123!"
                        ))))
                .andExpect(status().isForbidden());
    }
}

