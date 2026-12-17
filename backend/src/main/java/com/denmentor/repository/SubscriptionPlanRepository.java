package com.denmentor.repository;

import com.denmentor.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, UUID> {
    List<SubscriptionPlan> findAllByActiveTrueOrderBySortOrderAsc();
    List<SubscriptionPlan> findAllByOrderBySortOrderAsc();
    Optional<SubscriptionPlan> findByCodeIgnoreCase(String code);
}

