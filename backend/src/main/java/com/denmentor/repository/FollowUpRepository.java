package com.denmentor.repository;

import com.denmentor.entity.FollowUp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FollowUpRepository extends JpaRepository<FollowUp, UUID> {
    Optional<FollowUp> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);

    @Query("""
            SELECT f FROM FollowUp f
            WHERE f.organizationId = :orgId AND f.deletedAt IS NULL
            ORDER BY f.followUpDate ASC
            """)
    List<FollowUp> findAllActiveByOrg(@Param("orgId") UUID organizationId);

    List<FollowUp> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByFollowUpDateAsc(UUID organizationId, UUID patientId);
    long countByOrganizationIdAndStatusAndDeletedAtIsNull(UUID organizationId, String status);
    long countByOrganizationIdAndBranch_IdAndStatusAndDeletedAtIsNull(UUID organizationId, UUID branchId, String status);
}

