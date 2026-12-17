package com.denmentor.entity;

import com.denmentor.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "contact_inquiries")
public class ContactInquiry extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 180)
    private String fullName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "clinic_name", length = 200)
    private String clinicName;

    @Column(name = "branches_count")
    private Integer branchesCount = 1;

    @Column(name = "message", nullable = false)
    private String message;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "NEW";
}

