package com.denmentor.repository;

import com.denmentor.entity.BranchStaff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchStaffRepository extends JpaRepository<BranchStaff, UUID> {
    List<BranchStaff> findAllByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
    List<BranchStaff> findAllByOrganization_IdAndBranch_IdOrderByCreatedAtDesc(UUID organizationId, UUID branchId);

    @Query("SELECT bs FROM BranchStaff bs JOIN FETCH bs.branch WHERE bs.user.id = :userId AND bs.active = true")
    List<BranchStaff> findAllByUser_IdAndActiveTrue(@Param("userId") UUID userId);

    Optional<BranchStaff> findByIdAndOrganization_Id(UUID id, UUID organizationId);
    Optional<BranchStaff> findByBranch_IdAndUser_IdAndActiveTrue(UUID branchId, UUID userId);
    long countByOrganization_IdAndBranch_IdAndActiveTrue(UUID organizationId, UUID branchId);
}

