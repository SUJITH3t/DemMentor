package com.denmentor.repository;

import com.denmentor.entity.PatientMedicalHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PatientMedicalHistoryRepository extends JpaRepository<PatientMedicalHistory, UUID> {
    Optional<PatientMedicalHistory> findByOrganizationIdAndPatient_Id(UUID organizationId, UUID patientId);
}

