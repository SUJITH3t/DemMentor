package com.denmentor.repository;

import com.denmentor.entity.DentalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DentalServiceRepository extends JpaRepository<DentalService, UUID> {
    List<DentalService> findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(UUID organizationId);
    Optional<DentalService> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndNameIgnoreCaseAndDeletedAtIsNull(UUID organizationId, String name);
}

