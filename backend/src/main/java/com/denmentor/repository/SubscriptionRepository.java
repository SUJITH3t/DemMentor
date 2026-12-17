package com.denmentor.repository;

import com.denmentor.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {
    Optional<Subscription> findFirstByOrganization_IdAndStatusOrderByExpiryDateDesc(UUID organizationId, String status);
    Optional<Subscription> findFirstByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
    List<Subscription> findAllByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
    List<Subscription> findAllByOrderByCreatedAtDesc();
}

