package com.denmentor.repository;

import com.denmentor.entity.AppointmentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AppointmentStatusHistoryRepository extends JpaRepository<AppointmentStatusHistory, UUID> {
    List<AppointmentStatusHistory> findAllByAppointment_IdOrderByCreatedAtAsc(UUID appointmentId);
}

