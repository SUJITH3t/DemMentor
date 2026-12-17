package com.denmentor.repository;

import com.denmentor.entity.ContactInquiry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContactInquiryRepository extends JpaRepository<ContactInquiry, UUID> {
    List<ContactInquiry> findAllByOrderByCreatedAtDesc();
}

