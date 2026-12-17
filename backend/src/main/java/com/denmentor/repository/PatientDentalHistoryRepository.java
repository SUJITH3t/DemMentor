package com.denmentor.repository;

import com.denmentor.entity.PatientDentalHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientDentalHistoryRepository extends JpaRepository<PatientDentalHistory, UUID> {
    List<PatientDentalHistory> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByVisitDateDescCreatedAtDesc(
            UUID organizationId, UUID patientId);
    List<PatientDentalHistory> findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByVisitDateDescCreatedAtDesc(
            UUID organizationId, UUID patientId);
    Optional<PatientDentalHistory> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);
}

