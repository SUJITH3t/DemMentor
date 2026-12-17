package com.denmentor.repository;

import com.denmentor.entity.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TreatmentRepository extends JpaRepository<Treatment, UUID> {
    List<Treatment> findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(UUID organizationId);
    Optional<Treatment> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndNameIgnoreCaseAndDeletedAtIsNull(UUID organizationId, String name);
}

