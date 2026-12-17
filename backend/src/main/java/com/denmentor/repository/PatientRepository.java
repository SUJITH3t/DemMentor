package com.denmentor.repository;

import com.denmentor.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByIdAndOrganization_IdAndDeletedAtIsNull(UUID id, UUID organizationId);
    Optional<Patient> findByOrganization_IdAndUser_IdAndDeletedAtIsNull(UUID organizationId, UUID userId);
    Optional<Patient> findFirstByOrganization_IdAndPhoneAndDeletedAtIsNull(UUID organizationId, String phone);
    long countByOrganization_IdAndDeletedAtIsNull(UUID organizationId);
    long countByOrganization_IdAndPrimaryBranch_IdAndDeletedAtIsNull(UUID organizationId, UUID branchId);

    @Query("""
            SELECT p FROM Patient p
            WHERE p.organization.id = :orgId AND p.deletedAt IS NULL
            ORDER BY p.createdAt DESC
            """)
    List<Patient> findAllActiveByOrg(@Param("orgId") UUID organizationId);

    List<Patient> findTop5ByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID organizationId);
    List<Patient> findTop5ByOrganization_IdAndPrimaryBranch_IdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID organizationId, UUID branchId);
}

