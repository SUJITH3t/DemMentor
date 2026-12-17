package com.denmentor.service;

import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.entity.Branch;
import com.denmentor.entity.DentalXray;
import com.denmentor.entity.Patient;
import com.denmentor.entity.PatientDocument;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.entity.TreatmentRecord;
import com.denmentor.entity.User;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.DentalXrayRepository;
import com.denmentor.repository.PatientDocumentRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.TreatmentRecordRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final TenantAccessService tenantAccessService;
    private final PrivateFileStorageService storageService;
    private final PatientDocumentRepository documentRepository;
    private final DentalXrayRepository xrayRepository;
    private final PatientRepository patientRepository;
    private final BranchRepository branchRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public record FilePayload(byte[] bytes, String contentType, String fileName) {}

    @Transactional(readOnly = true)
    public List<ClinicalDtos.DocumentResponse> listPatientDocuments(UUID patientId) {
        UUID orgId = tenantAccessService.requireOrganizationId();
        return documentRepository
                .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByCreatedAtDesc(orgId, patientId)
                .stream()
                .map(this::toDocResponse)
                .toList();
    }

    @Transactional
    public ClinicalDtos.DocumentResponse uploadDocument(
            UUID patientId,
            UUID branchId,
            UUID treatmentRecordId,
            String category,
            String title,
            String notes,
            boolean sharedWithPatient,
            MultipartFile file
    ) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActivePlanFeature(orgId,
                SubscriptionPlan::isXrayDocumentVaultEnabled, "X-Ray & Document Vault");

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        User uploader = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        PrivateFileStorageService.StoredFile stored = storageService.store(orgId, patientId, file);

        PatientDocument doc = new PatientDocument();
        doc.setOrganizationId(orgId);
        doc.setBranch(branch);
        doc.setPatient(patient);
        doc.setUploadedByUser(uploader);
        if (treatmentRecordId != null) {
            TreatmentRecord tr = treatmentRecordRepository
                    .findByIdAndOrganizationIdAndDeletedAtIsNull(treatmentRecordId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Treatment record not found"));
            doc.setTreatmentRecord(tr);
        }
        doc.setDocumentCategory(category == null ? "REPORT" : category.trim().toUpperCase());
        doc.setTitle(title.trim());
        doc.setOriginalFileName(stored.originalFileName());
        doc.setStorageKey(stored.storageKey());
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.fileSizeBytes());
        doc.setNotes(notes);
        doc.setSharedWithPatient(sharedWithPatient);
        doc = documentRepository.save(doc);

        auditLogService.log(orgId, branch.getId(), "DOCUMENT_UPLOADED", "PATIENT_DOCUMENT",
                doc.getId().toString(), "Uploaded " + doc.getDocumentCategory() + ": " + doc.getTitle());
        return toDocResponse(doc);
    }

    @Transactional(readOnly = true)
    public FilePayload downloadDocumentForClinic(UUID documentId) {
        UUID orgId = tenantAccessService.requireOrganizationId();
        PatientDocument doc = documentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(documentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        return new FilePayload(storageService.load(doc.getStorageKey()), doc.getContentType(), doc.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.XrayResponse> listPatientXrays(UUID patientId) {
        UUID orgId = tenantAccessService.requireOrganizationId();
        return xrayRepository
                .findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(orgId, patientId)
                .stream()
                .map(this::toXrayResponse)
                .toList();
    }

    @Transactional
    public ClinicalDtos.XrayResponse uploadXray(
            UUID patientId,
            UUID branchId,
            UUID treatmentRecordId,
            String xrayType,
            String toothNumbers,
            String title,
            String findings,
            LocalDate takenAt,
            boolean sharedWithPatient,
            MultipartFile file
    ) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActivePlanFeature(orgId,
                SubscriptionPlan::isXrayDocumentVaultEnabled, "X-Ray & Document Vault");

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        User uploader = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        PrivateFileStorageService.StoredFile stored = storageService.store(orgId, patientId, file);

        DentalXray xray = new DentalXray();
        xray.setOrganizationId(orgId);
        xray.setBranch(branch);
        xray.setPatient(patient);
        xray.setUploadedByUser(uploader);
        if (treatmentRecordId != null) {
            TreatmentRecord tr = treatmentRecordRepository
                    .findByIdAndOrganizationIdAndDeletedAtIsNull(treatmentRecordId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Treatment record not found"));
            xray.setTreatmentRecord(tr);
        }
        xray.setXrayType(xrayType == null ? "IOPA" : xrayType.trim().toUpperCase());
        xray.setToothNumbers(toothNumbers);
        xray.setTitle(title.trim());
        xray.setOriginalFileName(stored.originalFileName());
        xray.setStorageKey(stored.storageKey());
        xray.setContentType(stored.contentType());
        xray.setFileSizeBytes(stored.fileSizeBytes());
        xray.setFindings(findings);
        xray.setTakenAt(takenAt != null ? takenAt : LocalDate.now());
        xray.setSharedWithPatient(sharedWithPatient);
        xray = xrayRepository.save(xray);

        auditLogService.log(orgId, branch.getId(), "XRAY_UPLOADED", "DENTAL_XRAY",
                xray.getId().toString(), "Uploaded " + xray.getXrayType() + ": " + xray.getTitle());
        return toXrayResponse(xray);
    }

    @Transactional(readOnly = true)
    public FilePayload downloadXrayForClinic(UUID xrayId) {
        UUID orgId = tenantAccessService.requireOrganizationId();
        DentalXray xray = xrayRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(xrayId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Dental X-ray not found"));
        return new FilePayload(storageService.load(xray.getStorageKey()), xray.getContentType(), xray.getOriginalFileName());
    }

    public ClinicalDtos.DocumentResponse toDocResponse(PatientDocument d) {
        return ClinicalDtos.DocumentResponse.builder()
                .id(d.getId())
                .branchId(d.getBranch().getId())
                .patientId(d.getPatient().getId())
                .treatmentRecordId(d.getTreatmentRecord() != null ? d.getTreatmentRecord().getId() : null)
                .documentCategory(d.getDocumentCategory())
                .title(d.getTitle())
                .originalFileName(d.getOriginalFileName())
                .contentType(d.getContentType())
                .fileSizeBytes(d.getFileSizeBytes())
                .notes(d.getNotes())
                .sharedWithPatient(d.isSharedWithPatient())
                .createdAt(d.getCreatedAt())
                .build();
    }

    public ClinicalDtos.XrayResponse toXrayResponse(DentalXray x) {
        return ClinicalDtos.XrayResponse.builder()
                .id(x.getId())
                .branchId(x.getBranch().getId())
                .patientId(x.getPatient().getId())
                .treatmentRecordId(x.getTreatmentRecord() != null ? x.getTreatmentRecord().getId() : null)
                .xrayType(x.getXrayType())
                .toothNumbers(x.getToothNumbers())
                .title(x.getTitle())
                .originalFileName(x.getOriginalFileName())
                .contentType(x.getContentType())
                .fileSizeBytes(x.getFileSizeBytes())
                .findings(x.getFindings())
                .takenAt(x.getTakenAt())
                .sharedWithPatient(x.isSharedWithPatient())
                .createdAt(x.getCreatedAt())
                .build();
    }
}

