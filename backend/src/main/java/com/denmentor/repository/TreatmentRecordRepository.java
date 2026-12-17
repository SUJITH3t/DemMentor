package com.denmentor.repository;

import com.denmentor.entity.TreatmentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TreatmentRecordRepository extends JpaRepository<TreatmentRecord, UUID> {
    Optional<TreatmentRecord> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);

    @Query("""
            SELECT t FROM TreatmentRecord t
            WHERE t.organizationId = :orgId AND t.deletedAt IS NULL
            ORDER BY t.treatmentDate DESC, t.createdAt DESC
            """)
    List<TreatmentRecord> findAllActiveByOrg(@Param("orgId") UUID organizationId);

    List<TreatmentRecord> findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByTreatmentDateDesc(
            UUID organizationId, UUID patientId);
}

