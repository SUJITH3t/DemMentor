package com.denmentor.repository;

import com.denmentor.entity.PatientDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientDocumentRepository extends JpaRepository<PatientDocument, UUID> {
    List<PatientDocument> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID organizationId, UUID patientId);
    List<PatientDocument> findAllByOrganizationIdAndTreatmentRecord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID organizationId, UUID treatmentRecordId);
    List<PatientDocument> findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByCreatedAtDesc(UUID organizationId, UUID patientId);
    Optional<PatientDocument> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);
}

