package com.denmentor.repository;

import com.denmentor.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findTop50ByUser_IdOrderByCreatedAtDesc(UUID userId);
    Optional<Notification> findByIdAndUser_Id(UUID id, UUID userId);
    long countByUser_IdAndReadFalse(UUID userId);
}

