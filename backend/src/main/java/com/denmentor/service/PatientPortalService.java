package com.denmentor.service;

import com.denmentor.dto.appointment.AppointmentDtos;
import com.denmentor.dto.branch.BranchDtos;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.dto.patient.PatientDtos;
import com.denmentor.dto.patientportal.PatientPortalDtos;
import com.denmentor.entity.Appointment;
import com.denmentor.entity.Branch;
import com.denmentor.entity.BranchService;
import com.denmentor.entity.ChatConversation;
import com.denmentor.entity.DentalService;
import com.denmentor.entity.DentalXray;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Patient;
import com.denmentor.entity.PatientClinicLink;
import com.denmentor.entity.PatientDocument;
import com.denmentor.entity.Prescription;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.entity.User;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ForbiddenException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.AppointmentRepository;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.BranchServiceRepository;
import com.denmentor.repository.ChatConversationRepository;
import com.denmentor.repository.DentalServiceRepository;
import com.denmentor.repository.DentalXrayRepository;
import com.denmentor.repository.FollowUpRepository;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.PatientClinicLinkRepository;
import com.denmentor.repository.PatientDentalHistoryRepository;
import com.denmentor.repository.PatientDocumentRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.PrescriptionRepository;
import com.denmentor.repository.TreatmentRecordRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientPortalService {

    private final TenantAccessService tenantAccessService;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;
    private final BranchServiceRepository branchServiceRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final PatientRepository patientRepository;
    private final PatientClinicLinkRepository clinicLinkRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientDentalHistoryRepository dentalHistoryRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PatientDocumentRepository documentRepository;
    private final DentalXrayRepository xrayRepository;
    private final FollowUpRepository followUpRepository;
    private final ChatConversationRepository chatConversationRepository;
    private final AppointmentService appointmentService;
    private final BranchManagementService branchManagementService;
    private final PatientService patientService;
    private final ClinicalService clinicalService;
    private final DocumentService documentService;
    private final ChatService chatService;
    private final PdfGenerationService pdfGenerationService;
    private final PrivateFileStorageService storageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Transactional
    public PatientPortalDtos.ConnectedClinicResponse connectClinic(PatientPortalDtos.ConnectClinicRequest req) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        User patientUser = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient user not found"));
        return linkPatientUserToClinic(patientUser, req.getClinicCode(), req.getPreferredBranchId());
    }

    @Transactional
    public PatientPortalDtos.ConnectedClinicResponse linkPatientUserToClinic(
            User patientUser, String clinicCode, UUID preferredBranchId) {
        Organization org = organizationRepository
                .findByClinicCodeIgnoreCaseAndDeletedAtIsNull(clinicCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid clinic invitation code: " + clinicCode));

        if (!"ACTIVE".equalsIgnoreCase(org.getStatus())) {
            throw new ForbiddenException("This clinic is currently inactive");
        }

        Optional<PatientClinicLink> existing = clinicLinkRepository
                .findByPatientUser_IdAndOrganization_Id(patientUser.getId(), org.getId());
        if (existing.isPresent()) {
            PatientClinicLink link = existing.get();
            link.setStatus("CONNECTED");
            link = clinicLinkRepository.save(link);
            return toConnectedClinicResponse(link);
        }

        Branch branch = preferredBranchId != null
                ? branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(preferredBranchId, org.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Selected branch not found"))
                : branchRepository.findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(org.getId())
                        .stream().findFirst().orElse(null);

        Patient patient = patientRepository.findByOrganization_IdAndUser_IdAndDeletedAtIsNull(org.getId(), patientUser.getId())
                .or(() -> patientUser.getPhone() != null
                        ? patientRepository.findFirstByOrganization_IdAndPhoneAndDeletedAtIsNull(org.getId(), patientUser.getPhone())
                        : Optional.empty())
                .orElseGet(() -> {
                    Patient p = new Patient();
                    p.setOrganization(org);
                    p.setPrimaryBranch(branch);
                    p.setPatientCode("PT-" + System.currentTimeMillis() % 1000000);
                    p.setFullName(patientUser.getFullName());
                    p.setPhone(patientUser.getPhone() != null ? patientUser.getPhone() : "N/A");
                    p.setEmail(patientUser.getEmail());
                    return p;
                });

        patient.setUser(patientUser);
        if (patient.getPrimaryBranch() == null) {
            patient.setPrimaryBranch(branch);
        }
        patient = patientRepository.save(patient);

        PatientClinicLink link = new PatientClinicLink();
        link.setPatientUser(patientUser);
        link.setOrganization(org);
        link.setPatient(patient);
        link.setBranch(branch);
        link.setClinicCodeUsed(org.getClinicCode());
        link.setStatus("CONNECTED");
        link.setConnectedAt(Instant.now());
        link = clinicLinkRepository.save(link);

        auditLogService.log(org.getId(), branch != null ? branch.getId() : null,
                "PATIENT_CONNECTED_APP", "PATIENT_CLINIC_LINK", link.getId().toString(),
                "Patient " + patientUser.getEmail() + " linked via clinic code");
        return toConnectedClinicResponse(link);
    }

    @Transactional(readOnly = true)
    public List<PatientPortalDtos.ConnectedClinicResponse> listConnectedClinics() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        return clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED")
                .stream()
                .map(this::toConnectedClinicResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BranchDtos.BranchServiceResponse> listBranchServicesForPatient(UUID organizationId, UUID branchId) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        requireLink(auth.getUserId(), organizationId);
        return branchServiceRepository
                .findAllByOrganizationIdAndBranch_IdAndAvailableTrueOrderByDentalService_NameAsc(organizationId, branchId)
                .stream()
                .map(bs -> BranchDtos.BranchServiceResponse.builder()
                        .id(bs.getId())
                        .branchId(bs.getBranch().getId())
                        .dentalServiceId(bs.getDentalService().getId())
                        .serviceName(bs.getDentalService().getName())
                        .category(bs.getDentalService().getCategory())
                        .price(bs.getPrice())
                        .durationMinutes(bs.getDurationMinutes())
                        .available(bs.isAvailable())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.AppointmentResponse> listMyAppointments() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<AppointmentDtos.AppointmentResponse> all = new ArrayList<>();
        for (PatientClinicLink link : links) {
            appointmentRepository
                    .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByAppointmentDateDescStartTimeDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(appointmentService::toResponse)
                    .forEach(all::add);
        }
        return all;
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse bookAppointment(PatientPortalDtos.PatientBookAppointmentRequest req) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        PatientClinicLink link = requireLink(auth.getUserId(), req.getOrganizationId());
        Organization org = link.getOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        User patientUser = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        DentalService service = null;
        int duration = 30;
        String serviceName = req.getServiceName();
        if (req.getDentalServiceId() != null) {
            service = dentalServiceRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getDentalServiceId(), org.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Dental service not found"));
            Optional<BranchService> bsOpt = branchServiceRepository
                    .findByOrganizationIdAndBranch_IdAndDentalService_Id(org.getId(), branch.getId(), service.getId());
            duration = bsOpt.map(BranchService::getDurationMinutes).orElse(service.getDurationMinutes());
            if (serviceName == null || serviceName.isBlank()) {
                serviceName = service.getName();
            }
        }

        LocalTime start = req.getStartTime();
        LocalTime end = start.plusMinutes(duration);
        User doctor = org.getOwnerUser();

        appointmentService.validateNoDoubleBooking(org.getId(), doctor.getId(), req.getAppointmentDate(), start, end, null);

        Appointment appt = new Appointment();
        appt.setOrganizationId(org.getId());
        appt.setBranch(branch);
        appt.setPatient(link.getPatient());
        appt.setDoctorUser(doctor);
        appt.setDentalService(service);
        appt.setServiceNameSnapshot(serviceName);
        appt.setAppointmentDate(req.getAppointmentDate());
        appt.setStartTime(start);
        appt.setEndTime(end);
        appt.setStatus("PENDING");
        appt.setNotes(req.getNotes());
        appt.setBookedByUser(patientUser);
        appt = appointmentRepository.save(appt);

        appointmentService.recordStatusHistory(org.getId(), appt, null, "PENDING", patientUser, "Booked via Patient App");
        notificationService.notifyUser(org.getId(), doctor, "APPOINTMENT_REMINDER",
                "New Patient Appointment Request",
                link.getPatient().getFullName() + " requested an appointment on " + req.getAppointmentDate() + " at " + start,
                appt.getId());

        return appointmentService.toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse rescheduleAppointment(
            UUID appointmentId,
            PatientPortalDtos.PatientRescheduleRequest req
    ) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        Appointment appt = findOwnedAppointment(auth.getUserId(), appointmentId);
        tenantAccessService.requireActiveSubscription(appt.getOrganizationId());

        long mins = java.time.Duration.between(appt.getStartTime(), appt.getEndTime()).toMinutes();
        LocalTime end = req.getStartTime().plusMinutes(mins > 0 ? mins : 30);

        appointmentService.validateNoDoubleBooking(
                appt.getOrganizationId(), appt.getDoctorUser().getId(),
                req.getAppointmentDate(), req.getStartTime(), end, appt.getId());

        appt.setAppointmentDate(req.getAppointmentDate());
        appt.setStartTime(req.getStartTime());
        appt.setEndTime(end);
        appt.setStatus("PENDING");
        appt = appointmentRepository.save(appt);

        User actor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId()).orElseThrow();
        appointmentService.recordStatusHistory(appt.getOrganizationId(), appt, appt.getStatus(), "PENDING", actor,
                req.getReason() != null ? req.getReason() : "Rescheduled by patient");
        return appointmentService.toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse cancelAppointment(UUID appointmentId, String reason) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        Appointment appt = findOwnedAppointment(auth.getUserId(), appointmentId);
        String prev = appt.getStatus();
        appt.setStatus("CANCELLED");
        appt.setCancellationReason(reason != null ? reason : "Cancelled by patient");
        appt = appointmentRepository.save(appt);

        User actor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId()).orElseThrow();
        appointmentService.recordStatusHistory(appt.getOrganizationId(), appt, prev, "CANCELLED", actor, appt.getCancellationReason());
        return appointmentService.toResponse(appt);
    }

    @Transactional(readOnly = true)
    public List<PatientDtos.DentalHistoryResponse> listMyDentalHistory() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<PatientDtos.DentalHistoryResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            dentalHistoryRepository
                    .findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByVisitDateDescCreatedAtDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(patientService::toDentalHistoryResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.TreatmentRecordResponse> listMyTreatments() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<ClinicalDtos.TreatmentRecordResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            treatmentRecordRepository
                    .findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByTreatmentDateDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(clinicalService::toTreatmentRecordResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.PrescriptionResponse> listMyPrescriptions() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<ClinicalDtos.PrescriptionResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            prescriptionRepository
                    .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByPrescriptionDateDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(clinicalService::toPrescriptionResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public byte[] downloadMyPrescriptionPdf(UUID prescriptionId) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        Prescription rx = prescriptionRepository.findById(prescriptionId)
                .filter(p -> p.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        if (rx.getPatient().getUser() == null || !rx.getPatient().getUser().getId().equals(auth.getUserId())) {
            throw new ForbiddenException("You can only download your own prescriptions");
        }
        Organization org = organizationRepository.findByIdAndDeletedAtIsNull(rx.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        return pdfGenerationService.generatePrescriptionPdf(rx, org);
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.DocumentResponse> listMySharedDocuments() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<ClinicalDtos.DocumentResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            documentRepository
                    .findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByCreatedAtDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(documentService::toDocResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public DocumentService.FilePayload downloadMyDocument(UUID documentId) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        PatientDocument doc = documentRepository.findById(documentId)
                .filter(d -> d.getDeletedAt() == null && d.isSharedWithPatient())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found or not shared"));
        if (doc.getPatient().getUser() == null || !doc.getPatient().getUser().getId().equals(auth.getUserId())) {
            throw new ForbiddenException("Access denied to this document");
        }
        return new DocumentService.FilePayload(storageService.load(doc.getStorageKey()), doc.getContentType(), doc.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.XrayResponse> listMySharedXrays() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<ClinicalDtos.XrayResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            xrayRepository
                    .findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByTakenAtDesc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(documentService::toXrayResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public DocumentService.FilePayload downloadMyXray(UUID xrayId) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        DentalXray xray = xrayRepository.findById(xrayId)
                .filter(x -> x.getDeletedAt() == null && x.isSharedWithPatient())
                .orElseThrow(() -> new ResourceNotFoundException("X-ray not found or not shared"));
        if (xray.getPatient().getUser() == null || !xray.getPatient().getUser().getId().equals(auth.getUserId())) {
            throw new ForbiddenException("Access denied to this X-ray");
        }
        return new DocumentService.FilePayload(storageService.load(xray.getStorageKey()), xray.getContentType(), xray.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.FollowUpResponse> listMyFollowUps() {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        List<ClinicalDtos.FollowUpResponse> list = new ArrayList<>();
        for (PatientClinicLink link : links) {
            followUpRepository
                    .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByFollowUpDateAsc(
                            link.getOrganization().getId(), link.getPatient().getId())
                    .stream()
                    .map(clinicalService::toFollowUpResponse)
                    .forEach(list::add);
        }
        return list;
    }

    @Transactional
    public ClinicalDtos.ChatConversationResponse startChatWithClinic(UUID organizationId) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        PatientClinicLink link = requireLink(auth.getUserId(), organizationId);
        tenantAccessService.requireActivePlanFeature(organizationId,
                SubscriptionPlan::isDoctorPatientChatEnabled, "Doctor-Patient Chat");

        User doctor = link.getOrganization().getOwnerUser();
        ChatConversation conv = chatConversationRepository
                .findByOrganizationIdAndPatient_IdAndDoctorUser_Id(organizationId, link.getPatient().getId(), doctor.getId())
                .orElseGet(() -> {
                    ChatConversation c = new ChatConversation();
                    c.setOrganizationId(organizationId);
                    c.setBranch(link.getBranch());
                    c.setPatient(link.getPatient());
                    c.setDoctorUser(doctor);
                    return chatConversationRepository.save(c);
                });
        return chatService.toConversationResponse(conv);
    }

    @Transactional
    public void updateMyProfile(PatientPortalDtos.UpdatePatientProfileRequest req) {
        AuthenticatedUser auth = tenantAccessService.requirePatientUser();
        User user = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            user.setFullName(req.getFullName().trim());
        }
        if (req.getPhone() != null && !req.getPhone().isBlank()) {
            user.setPhone(req.getPhone().trim());
        }
        userRepository.save(user);

        List<PatientClinicLink> links = clinicLinkRepository
                .findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(auth.getUserId(), "CONNECTED");
        for (PatientClinicLink link : links) {
            Patient p = link.getPatient();
            if (req.getFullName() != null && !req.getFullName().isBlank()) p.setFullName(req.getFullName().trim());
            if (req.getPhone() != null && !req.getPhone().isBlank()) p.setPhone(req.getPhone().trim());
            if (req.getDateOfBirth() != null) p.setDateOfBirth(req.getDateOfBirth());
            if (req.getGender() != null) p.setGender(req.getGender());
            if (req.getAddress() != null) p.setAddress(req.getAddress());
            patientRepository.save(p);
        }
    }

    private PatientClinicLink requireLink(UUID patientUserId, UUID organizationId) {
        return clinicLinkRepository.findByPatientUser_IdAndOrganization_IdAndStatus(patientUserId, organizationId, "CONNECTED")
                .orElseThrow(() -> new ForbiddenException("You are not connected to this dental clinic"));
    }

    private Appointment findOwnedAppointment(UUID patientUserId, UUID appointmentId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appt.getPatient().getUser() == null || !appt.getPatient().getUser().getId().equals(patientUserId)) {
            throw new ForbiddenException("You can only manage your own appointments");
        }
        if ("COMPLETED".equals(appt.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Completed appointments cannot be modified");
        }
        return appt;
    }

    private PatientPortalDtos.ConnectedClinicResponse toConnectedClinicResponse(PatientClinicLink link) {
        Organization org = link.getOrganization();
        List<BranchDtos.BranchResponse> branches = branchRepository
                .findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(org.getId())
                .stream()
                .filter(Branch::isActive)
                .map(branchManagementService::toBranchResponse)
                .toList();

        return PatientPortalDtos.ConnectedClinicResponse.builder()
                .linkId(link.getId())
                .organizationId(org.getId())
                .organizationName(org.getName())
                .clinicCode(org.getClinicCode())
                .doctorName(org.getOwnerUser().getFullName())
                .doctorSpecialization(org.getOwnerUser().getSpecialization())
                .clinicPhone(org.getPhone())
                .clinicEmail(org.getEmail())
                .patientId(link.getPatient().getId())
                .patientCode(link.getPatient().getPatientCode())
                .connectedAt(link.getConnectedAt())
                .branches(branches)
                .build();
    }
}

