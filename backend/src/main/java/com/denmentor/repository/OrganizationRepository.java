package com.denmentor.repository;

import com.denmentor.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
    Optional<Organization> findByIdAndDeletedAtIsNull(UUID id);
    Optional<Organization> findByClinicCodeIgnoreCaseAndDeletedAtIsNull(String clinicCode);
    Optional<Organization> findByOwnerUser_IdAndDeletedAtIsNull(UUID ownerUserId);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsByClinicCodeIgnoreCase(String clinicCode);
    List<Organization> findAllByDeletedAtIsNullOrderByCreatedAtDesc();
}

