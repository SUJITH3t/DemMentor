package com.denmentor.repository;

import com.denmentor.entity.Appointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    Optional<Appointment> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);

    @Query("""
            SELECT a FROM Appointment a
            WHERE a.organizationId = :orgId AND a.deletedAt IS NULL
            ORDER BY a.appointmentDate ASC, a.startTime ASC
            """)
    List<Appointment> findAllActiveByOrg(@Param("orgId") UUID organizationId);

    List<Appointment> findAllByOrganizationIdAndPatient_IdAndDeletedAtIsNullOrderByAppointmentDateDescStartTimeDesc(
            UUID organizationId, UUID patientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a FROM Appointment a
            WHERE a.organizationId = :orgId
              AND a.doctorUser.id = :doctorUserId
              AND a.appointmentDate = :date
              AND a.deletedAt IS NULL
              AND a.status IN ('PENDING', 'CONFIRMED')
              AND (:excludeId IS NULL OR a.id <> :excludeId)
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            """)
    List<Appointment> findOverlappingDoctorSlots(
            @Param("orgId") UUID organizationId,
            @Param("doctorUserId") UUID doctorUserId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") UUID excludeAppointmentId
    );

    long countByOrganizationIdAndAppointmentDateAndDeletedAtIsNull(UUID organizationId, LocalDate date);
    long countByOrganizationIdAndBranch_IdAndAppointmentDateAndDeletedAtIsNull(UUID organizationId, UUID branchId, LocalDate date);
    long countByOrganizationIdAndStatusAndDeletedAtIsNull(UUID organizationId, String status);
    long countByOrganizationIdAndBranch_IdAndStatusAndDeletedAtIsNull(UUID organizationId, UUID branchId, String status);
}

