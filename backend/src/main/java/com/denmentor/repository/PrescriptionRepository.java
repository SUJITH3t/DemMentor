package com.denmentor.repository;

import com.denmentor.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    Optional<Prescription> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);

    @Query("""
            SELECT p FROM Prescription p
            WHERE p.organizationId = :orgId AND p.deletedAt IS NULL
            ORDER BY p.prescriptionDate DESC, p.createdAt DESC
            """)
    List<Prescription> findAllActiveByOrg(@Param("orgId") UUID organizationId);

    List<Prescription> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByPrescriptionDateDesc(
            UUID organizationId, UUID patientId);
}

