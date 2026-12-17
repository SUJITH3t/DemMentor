package com.denmentor.repository;

import com.denmentor.entity.DentalXray;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DentalXrayRepository extends JpaRepository<DentalXray, UUID> {
    List<DentalXray> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(UUID organizationId, UUID patientId);
    List<DentalXray> findAllByOrganizationIdAndTreatmentRecord_IdAndDeletedAtIsNullOrderByTakenAtDesc(UUID organizationId, UUID treatmentRecordId);
    List<DentalXray> findAllByOrganizationIdAndPatient_IdAndSharedWithPatientTrueAndDeletedAtIsNullOrderByTakenAtDesc(UUID organizationId, UUID patientId);
    Optional<DentalXray> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);
}

