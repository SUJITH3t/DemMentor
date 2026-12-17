package com.denmentor.entity;

import com.denmentor.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlan extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 60)
    private String code;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "tagline", length = 255)
    private String tagline;

    @Column(name = "description")
    private String description;

    @Column(name = "monthly_price_inr", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyPriceInr;

    @Column(name = "yearly_price_inr", nullable = false, precision = 12, scale = 2)
    private BigDecimal yearlyPriceInr;

    @Column(name = "max_branches", nullable = false)
    private int maxBranches = 1;

    @Column(name = "max_staff_per_branch", nullable = false)
    private int maxStaffPerBranch = 2;

    @Column(name = "patient_mobile_app_enabled", nullable = false)
    private boolean patientMobileAppEnabled = true;

    @Column(name = "doctor_patient_chat_enabled", nullable = false)
    private boolean doctorPatientChatEnabled = false;

    @Column(name = "xray_document_vault_enabled", nullable = false)
    private boolean xrayDocumentVaultEnabled = false;

    @Column(name = "followup_reminders_enabled", nullable = false)
    private boolean followupRemindersEnabled = false;

    @Column(name = "staff_permissions_enabled", nullable = false)
    private boolean staffPermissionsEnabled = false;

    @Column(name = "priority_support_enabled", nullable = false)
    private boolean prioritySupportEnabled = false;

    @Column(name = "features_json", nullable = false)
    private String featuresJson = "[]";

    @Column(name = "is_popular", nullable = false)
    private boolean popular = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;
}

