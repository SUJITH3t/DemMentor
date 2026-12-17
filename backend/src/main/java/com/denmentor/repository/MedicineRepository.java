package com.denmentor.repository;

import com.denmentor.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MedicineRepository extends JpaRepository<Medicine, UUID> {
    @Query("""
            SELECT m FROM Medicine m
            WHERE m.deletedAt IS NULL AND m.active = true
              AND (m.organizationId IS NULL OR m.organizationId = :orgId)
            ORDER BY m.name ASC
            """)
    List<Medicine> findAvailableForOrg(@Param("orgId") UUID organizationId);
}

