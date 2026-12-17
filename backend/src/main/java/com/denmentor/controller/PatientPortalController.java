package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.appointment.AppointmentDtos;
import com.denmentor.dto.branch.BranchDtos;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.dto.patient.PatientDtos;
import com.denmentor.dto.patientportal.PatientPortalDtos;
import com.denmentor.service.DocumentService;
import com.denmentor.service.PatientPortalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patient")
@RequiredArgsConstructor
public class PatientPortalController {

    private final PatientPortalService patientPortalService;

    @PostMapping("/clinics/connect")
    public ResponseEntity<ApiResponse<PatientPortalDtos.ConnectedClinicResponse>> connectClinic(
            @Valid @RequestBody PatientPortalDtos.ConnectClinicRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Connected to dental clinic", patientPortalService.connectClinic(request)));
    }

    @GetMapping("/clinics")
    public ResponseEntity<ApiResponse<List<PatientPortalDtos.ConnectedClinicResponse>>> listClinics() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listConnectedClinics()));
    }

    @GetMapping("/clinics/{organizationId}/branches/{branchId}/services")
    public ResponseEntity<ApiResponse<List<BranchDtos.BranchServiceResponse>>> listBranchServices(
            @PathVariable UUID organizationId,
            @PathVariable UUID branchId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listBranchServicesForPatient(organizationId, branchId)));
    }

    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<List<AppointmentDtos.AppointmentResponse>>> listAppointments() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMyAppointments()));
    }

    @PostMapping("/appointments")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> bookAppointment(
            @Valid @RequestBody PatientPortalDtos.PatientBookAppointmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Appointment requested", patientPortalService.bookAppointment(request)));
    }

    @PatchMapping("/appointments/{appointmentId}/reschedule")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> reschedule(
            @PathVariable UUID appointmentId,
            @Valid @RequestBody PatientPortalDtos.PatientRescheduleRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment rescheduled",
                patientPortalService.rescheduleAppointment(appointmentId, request)));
    }

    @PatchMapping("/appointments/{appointmentId}/cancel")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> cancel(
            @PathVariable UUID appointmentId,
            @RequestParam(required = false) String reason
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment cancelled",
                patientPortalService.cancelAppointment(appointmentId, reason)));
    }

    @GetMapping("/dental-history")
    public ResponseEntity<ApiResponse<List<PatientDtos.DentalHistoryResponse>>> listDentalHistory() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMyDentalHistory()));
    }

    @GetMapping("/treatments")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.TreatmentRecordResponse>>> listTreatments() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMyTreatments()));
    }

    @GetMapping("/prescriptions")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.PrescriptionResponse>>> listPrescriptions() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMyPrescriptions()));
    }

    @GetMapping("/prescriptions/{prescriptionId}/pdf")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(@PathVariable UUID prescriptionId) {
        byte[] pdf = patientPortalService.downloadMyPrescriptionPdf(prescriptionId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"prescription-" + prescriptionId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/documents")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.DocumentResponse>>> listDocuments() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMySharedDocuments()));
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable UUID documentId) {
        DocumentService.FilePayload payload = patientPortalService.downloadMyDocument(documentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + payload.fileName() + "\"")
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(payload.bytes());
    }

    @GetMapping("/xrays")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.XrayResponse>>> listXrays() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMySharedXrays()));
    }

    @GetMapping("/xrays/{xrayId}/download")
    public ResponseEntity<byte[]> downloadXray(@PathVariable UUID xrayId) {
        DocumentService.FilePayload payload = patientPortalService.downloadMyXray(xrayId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + payload.fileName() + "\"")
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(payload.bytes());
    }

    @GetMapping("/follow-ups")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.FollowUpResponse>>> listFollowUps() {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.listMyFollowUps()));
    }

    @PostMapping("/chat/start/{organizationId}")
    public ResponseEntity<ApiResponse<ClinicalDtos.ChatConversationResponse>> startChat(@PathVariable UUID organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(patientPortalService.startChatWithClinic(organizationId)));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<Void>> updateProfile(
            @RequestBody PatientPortalDtos.UpdatePatientProfileRequest request
    ) {
        patientPortalService.updateMyProfile(request);
        return ResponseEntity.ok(ApiResponse.message("Profile updated"));
    }
}

