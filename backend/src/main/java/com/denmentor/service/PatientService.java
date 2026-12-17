package com.denmentor.service;

import com.denmentor.dto.patient.PatientDtos;
import com.denmentor.entity.Branch;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Patient;
import com.denmentor.entity.PatientDentalHistory;
import com.denmentor.entity.PatientMedicalHistory;
import com.denmentor.entity.User;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.PatientDentalHistoryRepository;
import com.denmentor.repository.PatientMedicalHistoryRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final TenantAccessService tenantAccessService;
    private final PatientRepository patientRepository;
    private final PatientMedicalHistoryRepository medicalHistoryRepository;
    private final PatientDentalHistoryRepository dentalHistoryRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<PatientDtos.PatientSummaryResponse> searchPatients(UUID branchId, String search) {
        AuthenticatedUser user = tenantAccessService.requireClinicMember();
        UUID orgId = user.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }

        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();
        List<Patient> results = patientRepository.findAllActiveByOrg(orgId).stream()
                .filter(p -> branchId == null || (p.getPrimaryBranch() != null && p.getPrimaryBranch().getId().equals(branchId)))
                .filter(p -> q == null
                        || p.getFullName().toLowerCase().contains(q)
                        || p.getPhone().toLowerCase().contains(q)
                        || p.getPatientCode().toLowerCase().contains(q))
                .toList();

        if (user.isBranchStaff() && branchId == null) {
            Set<UUID> allowed = user.getBranchPermissions().keySet();
            results = results.stream()
                    .filter(p -> p.getPrimaryBranch() != null && allowed.contains(p.getPrimaryBranch().getId()))
                    .toList();
        }
        return results.stream().map(this::toSummary).toList();
    }

    @Transactional
    public PatientDtos.PatientSummaryResponse createPatient(PatientDtos.UpsertPatientRequest req) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        Organization org = tenantAccessService.requireCurrentOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());
        tenantAccessService.requireBranchPermission(req.getPrimaryBranchId(), "PATIENT_REGISTER");

        Branch branch = resolveBranch(org.getId(), req.getPrimaryBranchId());
        Patient patient = new Patient();
        patient.setOrganization(org);
        patient.setPrimaryBranch(branch);
        patient.setPatientCode("PT-" + System.currentTimeMillis() % 1000000);
        applyPatientFields(patient, req);
        patient = patientRepository.save(patient);

        auditLogService.log(org.getId(), branch != null ? branch.getId() : null,
                "PATIENT_CREATED", "PATIENT", patient.getId().toString(),
                "Registered patient: " + patient.getFullName() + " by " + auth.getEmail());
        return toSummary(patient);
    }

    @Transactional
    public PatientDtos.PatientSummaryResponse updatePatient(UUID patientId, PatientDtos.UpsertPatientRequest req) {
        tenantAccessService.requireClinicMember();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        UUID branchCheck = req.getPrimaryBranchId() != null ? req.getPrimaryBranchId()
                : (patient.getPrimaryBranch() != null ? patient.getPrimaryBranch().getId() : null);
        tenantAccessService.requireBranchPermission(branchCheck, "PATIENT_REGISTER");

        if (req.getPrimaryBranchId() != null) {
            patient.setPrimaryBranch(resolveBranch(orgId, req.getPrimaryBranchId()));
        }
        applyPatientFields(patient, req);
        patient = patientRepository.save(patient);

        auditLogService.log(orgId, patient.getPrimaryBranch() != null ? patient.getPrimaryBranch().getId() : null,
                "PATIENT_UPDATED", "PATIENT", patient.getId().toString(), "Updated patient profile");
        return toSummary(patient);
    }

    @Transactional
    public void deletePatient(UUID patientId) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        patient.setDeletedAt(Instant.now());
        patientRepository.save(patient);
        auditLogService.log(orgId, null, "PATIENT_DELETED", "PATIENT", patientId.toString(), "Soft deleted patient");
    }

    @Transactional(readOnly = true)
    public PatientDtos.PatientFullProfileResponse getPatientProfile(UUID patientId) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        if (auth.isBranchStaff() && patient.getPrimaryBranch() != null) {
            tenantAccessService.requireBranchAccess(patient.getPrimaryBranch().getId());
        }

        boolean canViewClinical = auth.isDoctor() || (patient.getPrimaryBranch() != null
                && auth.hasBranchPermission(patient.getPrimaryBranch().getId(), "PATIENT_VIEW_CLINICAL"));

        PatientDtos.MedicalHistoryResponse medRes = null;
        List<PatientDtos.DentalHistoryResponse> dentalList = List.of();

        if (canViewClinical) {
            medRes = medicalHistoryRepository.findByOrganizationIdAndPatient_Id(orgId, patientId)
                    .map(this::toMedicalResponse)
                    .orElse(null);

            dentalList = dentalHistoryRepository
                    .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByVisitDateDescCreatedAtDesc(orgId, patientId)
                    .stream()
                    .map(this::toDentalHistoryResponse)
                    .toList();
        }

        return PatientDtos.PatientFullProfileResponse.builder()
                .patient(toSummary(patient))
                .address(patient.getAddress())
                .emergencyContactName(patient.getEmergencyContactName())
                .emergencyContactPhone(patient.getEmergencyContactPhone())
                .notes(patient.getNotes())
                .medicalHistory(medRes)
                .dentalHistory(dentalList)
                .build();
    }

    @Transactional
    public PatientDtos.MedicalHistoryResponse upsertMedicalHistory(
            UUID patientId,
            PatientDtos.UpsertMedicalHistoryRequest req
    ) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        PatientMedicalHistory mh = medicalHistoryRepository.findByOrganizationIdAndPatient_Id(orgId, patientId)
                .orElseGet(() -> {
                    PatientMedicalHistory created = new PatientMedicalHistory();
                    created.setOrganizationId(orgId);
                    created.setPatient(patient);
                    return created;
                });

        mh.setAllergies(req.getAllergies());
        mh.setCurrentMedications(req.getCurrentMedications());
        mh.setMedicalConditions(req.getMedicalConditions());
        mh.setBloodPressure(req.getBloodPressure());
        mh.setDiabetes(req.isDiabetes());
        mh.setHeartDisease(req.isHeartDisease());
        mh.setBleedingDisorder(req.isBleedingDisorder());
        mh.setPregnantOrNursing(req.isPregnantOrNursing());
        mh.setSmokingStatus(req.getSmokingStatus());
        mh.setAdditionalNotes(req.getAdditionalNotes());
        mh.setUpdatedByUserId(auth.getUserId());
        mh = medicalHistoryRepository.save(mh);

        auditLogService.log(orgId, null, "MEDICAL_HISTORY_UPDATED", "PATIENT", patientId.toString(),
                "Updated medical history");
        return toMedicalResponse(mh);
    }

    @Transactional
    public PatientDtos.DentalHistoryResponse addDentalHistory(
            UUID patientId,
            PatientDtos.CreateDentalHistoryRequest req
    ) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        User doctor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        PatientDentalHistory dh = new PatientDentalHistory();
        dh.setOrganizationId(orgId);
        dh.setBranch(branch);
        dh.setPatient(patient);
        dh.setRecordedByUser(doctor);
        dh.setVisitDate(req.getVisitDate());
        dh.setChiefComplaint(req.getChiefComplaint().trim());
        dh.setToothNumbers(req.getToothNumbers());
        dh.setToothConditionNotes(req.getToothConditionNotes());
        dh.setExaminationNotes(req.getExaminationNotes());
        dh.setPreviousDentalProblems(req.getPreviousDentalProblems());
        dh.setPreviousTreatmentsSummary(req.getPreviousTreatmentsSummary());
        dh.setTreatmentPerformed(req.getTreatmentPerformed());
        dh.setFollowUpDetails(req.getFollowUpDetails());
        dh.setSharedWithPatient(req.isSharedWithPatient());
        dh = dentalHistoryRepository.save(dh);

        auditLogService.log(orgId, branch.getId(), "DENTAL_HISTORY_ADDED", "PATIENT_DENTAL_HISTORY",
                dh.getId().toString(), "Recorded dental history for patient " + patient.getFullName());
        return toDentalHistoryResponse(dh);
    }

    private Branch resolveBranch(UUID orgId, UUID branchId) {
        if (branchId != null) {
            return branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        }
        return branchRepository.findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(orgId)
                .stream().findFirst().orElse(null);
    }

    private void applyPatientFields(Patient patient, PatientDtos.UpsertPatientRequest req) {
        patient.setFullName(req.getFullName().trim());
        patient.setPhone(req.getPhone().trim());
        patient.setEmail(req.getEmail());
        patient.setDateOfBirth(req.getDateOfBirth());
        patient.setAge(req.getAge());
        patient.setGender(req.getGender());
        patient.setBloodGroup(req.getBloodGroup());
        patient.setAddress(req.getAddress());
        patient.setEmergencyContactName(req.getEmergencyContactName());
        patient.setEmergencyContactPhone(req.getEmergencyContactPhone());
        patient.setNotes(req.getNotes());
    }

    public PatientDtos.PatientSummaryResponse toSummary(Patient p) {
        return PatientDtos.PatientSummaryResponse.builder()
                .id(p.getId())
                .organizationId(p.getOrganization().getId())
                .primaryBranchId(p.getPrimaryBranch() != null ? p.getPrimaryBranch().getId() : null)
                .primaryBranchName(p.getPrimaryBranch() != null ? p.getPrimaryBranch().getName() : null)
                .patientCode(p.getPatientCode())
                .fullName(p.getFullName())
                .phone(p.getPhone())
                .email(p.getEmail())
                .dateOfBirth(p.getDateOfBirth())
                .age(p.getAge())
                .gender(p.getGender())
                .bloodGroup(p.getBloodGroup())
                .linkedToMobileApp(p.getUser() != null)
                .createdAt(p.getCreatedAt())
                .build();
    }

    public PatientDtos.MedicalHistoryResponse toMedicalResponse(PatientMedicalHistory mh) {
        return PatientDtos.MedicalHistoryResponse.builder()
                .id(mh.getId())
                .allergies(mh.getAllergies())
                .currentMedications(mh.getCurrentMedications())
                .medicalConditions(mh.getMedicalConditions())
                .bloodPressure(mh.getBloodPressure())
                .diabetes(mh.isDiabetes())
                .heartDisease(mh.isHeartDisease())
                .bleedingDisorder(mh.isBleedingDisorder())
                .pregnantOrNursing(mh.isPregnantOrNursing())
                .smokingStatus(mh.getSmokingStatus())
                .additionalNotes(mh.getAdditionalNotes())
                .updatedAt(mh.getUpdatedAt())
                .build();
    }

    public PatientDtos.DentalHistoryResponse toDentalHistoryResponse(PatientDentalHistory dh) {
        return PatientDtos.DentalHistoryResponse.builder()
                .id(dh.getId())
                .branchId(dh.getBranch().getId())
                .branchName(dh.getBranch().getName())
                .patientId(dh.getPatient().getId())
                .recordedByDoctorName(dh.getRecordedByUser().getFullName())
                .visitDate(dh.getVisitDate())
                .chiefComplaint(dh.getChiefComplaint())
                .toothNumbers(dh.getToothNumbers())
                .toothConditionNotes(dh.getToothConditionNotes())
                .examinationNotes(dh.getExaminationNotes())
                .previousDentalProblems(dh.getPreviousDentalProblems())
                .previousTreatmentsSummary(dh.getPreviousTreatmentsSummary())
                .treatmentPerformed(dh.getTreatmentPerformed())
                .followUpDetails(dh.getFollowUpDetails())
                .sharedWithPatient(dh.isSharedWithPatient())
                .createdAt(dh.getCreatedAt())
                .build();
    }
}

