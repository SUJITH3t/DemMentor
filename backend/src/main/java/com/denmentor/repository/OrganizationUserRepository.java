package com.denmentor.repository;

import com.denmentor.entity.OrganizationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationUserRepository extends JpaRepository<OrganizationUser, UUID> {
    Optional<OrganizationUser> findByOrganization_IdAndUser_IdAndActiveTrue(UUID organizationId, UUID userId);

    @Query("SELECT ou FROM OrganizationUser ou JOIN FETCH ou.organization WHERE ou.user.id = :userId AND ou.active = true")
    List<OrganizationUser> findByUser_IdAndActiveTrue(@Param("userId") UUID userId);

    List<OrganizationUser> findByOrganization_IdAndActiveTrue(UUID organizationId);
}

