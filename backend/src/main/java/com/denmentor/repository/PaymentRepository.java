package com.denmentor.repository;

import com.denmentor.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    List<Payment> findAllByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
    List<Payment> findAllByOrderByCreatedAtDesc();
}

