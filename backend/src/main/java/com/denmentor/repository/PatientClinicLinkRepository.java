package com.denmentor.repository;

import com.denmentor.entity.PatientClinicLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientClinicLinkRepository extends JpaRepository<PatientClinicLink, UUID> {
    List<PatientClinicLink> findAllByPatientUser_IdAndStatusOrderByConnectedAtDesc(UUID patientUserId, String status);
    Optional<PatientClinicLink> findByPatientUser_IdAndOrganization_Id(UUID patientUserId, UUID organizationId);
    Optional<PatientClinicLink> findByPatientUser_IdAndOrganization_IdAndStatus(UUID patientUserId, UUID organizationId, String status);
}

