package com.denmentor.service;

import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.entity.Appointment;
import com.denmentor.entity.Branch;
import com.denmentor.entity.FollowUp;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Patient;
import com.denmentor.entity.Prescription;
import com.denmentor.entity.PrescriptionItem;
import com.denmentor.entity.Treatment;
import com.denmentor.entity.TreatmentRecord;
import com.denmentor.entity.User;
import com.denmentor.exception.ConflictException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.AppointmentRepository;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.FollowUpRepository;
import com.denmentor.repository.MedicineRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.PrescriptionRepository;
import com.denmentor.repository.TreatmentRecordRepository;
import com.denmentor.repository.TreatmentRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClinicalService {

    private final TenantAccessService tenantAccessService;
    private final TreatmentRepository treatmentRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicineRepository medicineRepository;
    private final FollowUpRepository followUpRepository;
    private final BranchRepository branchRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PdfGenerationService pdfGenerationService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    // --- Treatment Catalog ---
    @Transactional(readOnly = true)
    public List<ClinicalDtos.TreatmentCatalogResponse> listTreatmentCatalog() {
        UUID orgId = tenantAccessService.requireOrganizationId();
        return treatmentRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(orgId).stream()
                .map(t -> ClinicalDtos.TreatmentCatalogResponse.builder()
                        .id(t.getId())
                        .name(t.getName())
                        .category(t.getCategory())
                        .description(t.getDescription())
                        .defaultCost(t.getDefaultCost())
                        .custom(t.isCustom())
                        .active(t.isActive())
                        .build())
                .toList();
    }

    @Transactional
    public ClinicalDtos.TreatmentCatalogResponse createCustomTreatment(ClinicalDtos.UpsertTreatmentCatalogRequest req) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        if (treatmentRepository.existsByOrganizationIdAndNameIgnoreCaseAndDeletedAtIsNull(orgId, req.getName().trim())) {
            throw new ConflictException("Treatment '" + req.getName() + "' already exists");
        }
        Treatment t = new Treatment();
        t.setOrganizationId(orgId);
        t.setName(req.getName().trim());
        t.setCategory(req.getCategory().trim());
        t.setDescription(req.getDescription());
        t.setDefaultCost(req.getDefaultCost());
        t.setCustom(true);
        t.setActive(req.isActive());
        t = treatmentRepository.save(t);
        return ClinicalDtos.TreatmentCatalogResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .category(t.getCategory())
                .description(t.getDescription())
                .defaultCost(t.getDefaultCost())
                .custom(t.isCustom())
                .active(t.isActive())
                .build();
    }

    // --- Treatment Records ---
    @Transactional(readOnly = true)
    public List<ClinicalDtos.TreatmentRecordResponse> listTreatmentRecords(UUID branchId, UUID patientId) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }
        List<TreatmentRecord> records = treatmentRecordRepository.findAllActiveByOrg(orgId).stream()
                .filter(r -> branchId == null || r.getBranch().getId().equals(branchId))
                .filter(r -> patientId == null || r.getPatient().getId().equals(patientId))
                .toList();
        if (auth.isBranchStaff() && branchId == null) {
            Set<UUID> allowed = auth.getBranchPermissions().keySet();
            records = records.stream().filter(r -> allowed.contains(r.getBranch().getId())).toList();
        }
        return records.stream().map(this::toTreatmentRecordResponse).toList();
    }

    @Transactional
    public ClinicalDtos.TreatmentRecordResponse createTreatmentRecord(ClinicalDtos.CreateTreatmentRecordRequest req) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getPatientId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User doctor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        TreatmentRecord rec = new TreatmentRecord();
        rec.setOrganizationId(orgId);
        rec.setBranch(branch);
        rec.setPatient(patient);
        rec.setDoctorUser(doctor);
        if (req.getTreatmentId() != null) {
            Treatment t = treatmentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getTreatmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Treatment catalog item not found"));
            rec.setTreatment(t);
        }
        if (req.getAppointmentId() != null) {
            Appointment a = appointmentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getAppointmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
            rec.setAppointment(a);
        }
        rec.setTreatmentName(req.getTreatmentName().trim());
        rec.setTreatmentCategory(req.getTreatmentCategory().trim());
        rec.setDescription(req.getDescription());
        rec.setToothNumbers(req.getToothNumbers());
        rec.setTreatmentCost(req.getTreatmentCost());
        rec.setTreatmentDate(req.getTreatmentDate());
        rec.setStatus(req.getStatus() == null ? "PLANNED" : req.getStatus().toUpperCase());
        rec.setDoctorNotes(req.getDoctorNotes());
        rec.setSharedWithPatient(req.isSharedWithPatient());
        rec = treatmentRecordRepository.save(rec);

        auditLogService.log(orgId, branch.getId(), "TREATMENT_CREATED", "TREATMENT_RECORD",
                rec.getId().toString(), rec.getTreatmentName() + " for " + patient.getFullName());
        return toTreatmentRecordResponse(rec);
    }

    @Transactional
    public ClinicalDtos.TreatmentRecordResponse updateTreatmentRecordStatus(UUID recordId, String status) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        TreatmentRecord rec = treatmentRecordRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(recordId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment record not found"));
        rec.setStatus(status.trim().toUpperCase());
        rec = treatmentRecordRepository.save(rec);
        return toTreatmentRecordResponse(rec);
    }

    // --- Medicines & Prescriptions ---
    @Transactional(readOnly = true)
    public List<ClinicalDtos.MedicineResponse> listMedicines() {
        UUID orgId = tenantAccessService.requireOrganizationId();
        return medicineRepository.findAvailableForOrg(orgId).stream()
                .map(m -> ClinicalDtos.MedicineResponse.builder()
                        .id(m.getId())
                        .name(m.getName())
                        .genericName(m.getGenericName())
                        .defaultDosage(m.getDefaultDosage())
                        .defaultFrequency(m.getDefaultFrequency())
                        .defaultDuration(m.getDefaultDuration())
                        .instructions(m.getInstructions())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.PrescriptionResponse> listPrescriptions(UUID branchId, UUID patientId) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }
        List<Prescription> list = prescriptionRepository.findAllActiveByOrg(orgId).stream()
                .filter(p -> branchId == null || p.getBranch().getId().equals(branchId))
                .filter(p -> patientId == null || p.getPatient().getId().equals(patientId))
                .toList();
        if (auth.isBranchStaff() && branchId == null) {
            Set<UUID> allowed = auth.getBranchPermissions().keySet();
            list = list.stream().filter(p -> allowed.contains(p.getBranch().getId())).toList();
        }
        return list.stream().map(this::toPrescriptionResponse).toList();
    }

    @Transactional
    public ClinicalDtos.PrescriptionResponse createPrescription(ClinicalDtos.CreatePrescriptionRequest req) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getPatientId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User doctor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        Prescription rx = new Prescription();
        rx.setOrganizationId(org.getId());
        rx.setBranch(branch);
        rx.setPatient(patient);
        rx.setDoctorUser(doctor);
        if (req.getAppointmentId() != null) {
            Appointment appt = appointmentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getAppointmentId(), org.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
            rx.setAppointment(appt);
        }
        rx.setPrescriptionNumber("RX-" + System.currentTimeMillis() % 10000000);
        rx.setPrescriptionDate(req.getPrescriptionDate() != null ? req.getPrescriptionDate() : LocalDate.now());
        rx.setDiagnosis(req.getDiagnosis());
        rx.setAdditionalNotes(req.getAdditionalNotes());

        for (ClinicalDtos.PrescriptionItemRequest itemReq : req.getItems()) {
            PrescriptionItem item = new PrescriptionItem();
            item.setOrganizationId(org.getId());
            item.setPrescription(rx);
            item.setMedicineName(itemReq.getMedicineName().trim());
            item.setDosage(itemReq.getDosage().trim());
            item.setFrequency(itemReq.getFrequency().trim());
            item.setDuration(itemReq.getDuration().trim());
            item.setInstructions(itemReq.getInstructions());
            rx.getItems().add(item);
        }

        rx = prescriptionRepository.save(rx);
        auditLogService.log(org.getId(), branch.getId(), "PRESCRIPTION_CREATED", "PRESCRIPTION",
                rx.getId().toString(), "Issued prescription " + rx.getPrescriptionNumber());

        if (patient.getUser() != null) {
            notificationService.notifyUser(org.getId(), patient.getUser(), "NEW_PRESCRIPTION",
                    "New Prescription Issued",
                    "Dr. " + doctor.getFullName() + " issued prescription #" + rx.getPrescriptionNumber(),
                    rx.getId());
        }
        return toPrescriptionResponse(rx);
    }

    @Transactional(readOnly = true)
    public byte[] generatePrescriptionPdf(UUID prescriptionId) {
        Organization org = tenantAccessService.requireCurrentOrganization();
        Prescription rx = prescriptionRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(prescriptionId, org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        return pdfGenerationService.generatePrescriptionPdf(rx, org);
    }

    // --- Follow-ups ---
    @Transactional(readOnly = true)
    public List<ClinicalDtos.FollowUpResponse> listFollowUps(UUID branchId, String status) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }
        String normalized = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        List<FollowUp> list = followUpRepository.findAllActiveByOrg(orgId).stream()
                .filter(f -> branchId == null || f.getBranch().getId().equals(branchId))
                .filter(f -> normalized == null || normalized.equals(f.getStatus()))
                .toList();
        if (auth.isBranchStaff() && branchId == null) {
            Set<UUID> allowed = auth.getBranchPermissions().keySet();
            list = list.stream().filter(f -> allowed.contains(f.getBranch().getId())).toList();
        }
        return list.stream().map(this::toFollowUpResponse).toList();
    }

    @Transactional
    public ClinicalDtos.FollowUpResponse createFollowUp(ClinicalDtos.CreateFollowUpRequest req) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getPatientId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User doctor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        FollowUp fu = new FollowUp();
        fu.setOrganizationId(orgId);
        fu.setBranch(branch);
        fu.setPatient(patient);
        fu.setDoctorUser(doctor);
        if (req.getTreatmentRecordId() != null) {
            TreatmentRecord tr = treatmentRecordRepository
                    .findByIdAndOrganizationIdAndDeletedAtIsNull(req.getTreatmentRecordId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Treatment record not found"));
            fu.setTreatmentRecord(tr);
        }
        fu.setFollowUpDate(req.getFollowUpDate());
        fu.setInstructions(req.getInstructions().trim());
        fu.setStatus("UPCOMING");
        fu = followUpRepository.save(fu);

        if (patient.getUser() != null) {
            notificationService.notifyUser(orgId, patient.getUser(), "FOLLOW_UP_REMINDER",
                    "Follow-Up Scheduled",
                    "Follow-up scheduled for " + req.getFollowUpDate() + ": " + req.getInstructions(),
                    fu.getId());
        }
        auditLogService.log(orgId, branch.getId(), "FOLLOWUP_CREATED", "FOLLOW_UP",
                fu.getId().toString(), "Follow-up on " + req.getFollowUpDate());
        return toFollowUpResponse(fu);
    }

    @Transactional
    public ClinicalDtos.FollowUpResponse updateFollowUpStatus(UUID followUpId, String status) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        FollowUp fu = followUpRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(followUpId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Follow-up not found"));
        String next = status.trim().toUpperCase();
        fu.setStatus(next);
        if ("COMPLETED".equals(next)) {
            fu.setCompletedAt(Instant.now());
        }
        fu = followUpRepository.save(fu);
        return toFollowUpResponse(fu);
    }

    @Transactional
    public ClinicalDtos.FollowUpResponse sendFollowUpReminder(UUID followUpId) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActivePlanFeature(orgId,
                plan -> plan.isFollowupRemindersEnabled(), "Follow-up reminders");

        FollowUp fu = followUpRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(followUpId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Follow-up not found"));
        if (fu.getPatient().getUser() != null) {
            notificationService.notifyUser(orgId, fu.getPatient().getUser(), "FOLLOW_UP_REMINDER",
                    "Dental Follow-Up Reminder",
                    "Reminder for your follow-up on " + fu.getFollowUpDate() + " at " + fu.getBranch().getName(),
                    fu.getId());
        }
        fu.setReminderSent(true);
        fu = followUpRepository.save(fu);
        return toFollowUpResponse(fu);
    }

    public ClinicalDtos.TreatmentRecordResponse toTreatmentRecordResponse(TreatmentRecord r) {
        return ClinicalDtos.TreatmentRecordResponse.builder()
                .id(r.getId())
                .branchId(r.getBranch().getId())
                .branchName(r.getBranch().getName())
                .patientId(r.getPatient().getId())
                .patientName(r.getPatient().getFullName())
                .doctorUserId(r.getDoctorUser().getId())
                .doctorName(r.getDoctorUser().getFullName())
                .treatmentName(r.getTreatmentName())
                .treatmentCategory(r.getTreatmentCategory())
                .description(r.getDescription())
                .toothNumbers(r.getToothNumbers())
                .treatmentCost(r.getTreatmentCost())
                .treatmentDate(r.getTreatmentDate())
                .status(r.getStatus())
                .doctorNotes(r.getDoctorNotes())
                .sharedWithPatient(r.isSharedWithPatient())
                .createdAt(r.getCreatedAt())
                .build();
    }

    public ClinicalDtos.PrescriptionResponse toPrescriptionResponse(Prescription p) {
        return ClinicalDtos.PrescriptionResponse.builder()
                .id(p.getId())
                .branchId(p.getBranch().getId())
                .branchName(p.getBranch().getName())
                .patientId(p.getPatient().getId())
                .patientName(p.getPatient().getFullName())
                .doctorName(p.getDoctorUser().getFullName())
                .prescriptionNumber(p.getPrescriptionNumber())
                .prescriptionDate(p.getPrescriptionDate())
                .diagnosis(p.getDiagnosis())
                .additionalNotes(p.getAdditionalNotes())
                .items(p.getItems().stream()
                        .map(i -> ClinicalDtos.PrescriptionItemResponse.builder()
                                .id(i.getId())
                                .medicineName(i.getMedicineName())
                                .dosage(i.getDosage())
                                .frequency(i.getFrequency())
                                .duration(i.getDuration())
                                .instructions(i.getInstructions())
                                .build())
                        .toList())
                .createdAt(p.getCreatedAt())
                .build();
    }

    public ClinicalDtos.FollowUpResponse toFollowUpResponse(FollowUp f) {
        return ClinicalDtos.FollowUpResponse.builder()
                .id(f.getId())
                .branchId(f.getBranch().getId())
                .branchName(f.getBranch().getName())
                .patientId(f.getPatient().getId())
                .patientName(f.getPatient().getFullName())
                .patientPhone(f.getPatient().getPhone())
                .treatmentRecordId(f.getTreatmentRecord() != null ? f.getTreatmentRecord().getId() : null)
                .treatmentName(f.getTreatmentRecord() != null ? f.getTreatmentRecord().getTreatmentName() : null)
                .doctorName(f.getDoctorUser().getFullName())
                .followUpDate(f.getFollowUpDate())
                .instructions(f.getInstructions())
                .status(f.getStatus())
                .reminderSent(f.isReminderSent())
                .completedAt(f.getCompletedAt())
                .createdAt(f.getCreatedAt())
                .build();
    }
}

