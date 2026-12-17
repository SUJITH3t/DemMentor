package com.denmentor.repository;

import com.denmentor.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findAllByOrganization_IdOrderByIssuedAtDesc(UUID organizationId);
    Optional<Invoice> findByIdAndOrganization_Id(UUID id, UUID organizationId);
    List<Invoice> findAllByOrderByIssuedAtDesc();
}

