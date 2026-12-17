package com.denmentor.repository;

import com.denmentor.entity.BranchService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchServiceRepository extends JpaRepository<BranchService, UUID> {
    List<BranchService> findAllByOrganizationIdAndBranch_IdOrderByDentalService_NameAsc(UUID organizationId, UUID branchId);
    List<BranchService> findAllByOrganizationIdAndBranch_IdAndAvailableTrueOrderByDentalService_NameAsc(UUID organizationId, UUID branchId);
    Optional<BranchService> findByOrganizationIdAndBranch_IdAndDentalService_Id(UUID organizationId, UUID branchId, UUID dentalServiceId);
}

