package com.denmentor.repository;

import com.denmentor.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID organizationId);
    Optional<Branch> findByIdAndOrganization_IdAndDeletedAtIsNull(UUID id, UUID organizationId);
    long countByOrganization_IdAndDeletedAtIsNullAndActiveTrue(UUID organizationId);
    long countByOrganization_IdAndDeletedAtIsNull(UUID organizationId);
    long countByDeletedAtIsNull();
    boolean existsByOrganization_IdAndBranchCodeIgnoreCaseAndDeletedAtIsNull(UUID organizationId, String branchCode);
}

