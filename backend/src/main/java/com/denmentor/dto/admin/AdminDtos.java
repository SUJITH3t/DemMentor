package com.denmentor.dto.admin;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class AdminDtos {

    @Data
    @Builder
    public static class PlatformOverviewResponse {
        private long totalDoctors;
        private long totalOrganizations;
        private long totalBranches;
        private long activeSubscriptions;
        private long totalPaymentsVerified;
        private BigDecimal totalRevenueInr;
        private long openInquiries;
    }

    @Data
    @Builder
    public static class DoctorOrganizationSummary {
        private UUID doctorUserId;
        private String doctorName;
        private String doctorEmail;
        private String doctorPhone;
        private String doctorStatus;
        private UUID organizationId;
        private String organizationName;
        private String clinicCode;
        private String organizationStatus;
        private long branchCount;
        private String subscriptionStatus;
        private String planName;
        private Instant subscriptionExpiry;
        private Instant createdAt;
    }

    @Data
    public static class UpsertPlanRequest {
        @NotBlank
        private String code;
        @NotBlank
        private String name;
        private String tagline;
        private String description;
        @NotNull
        @DecimalMin("0.00")
        private BigDecimal monthlyPriceInr;
        @NotNull
        @DecimalMin("0.00")
        private BigDecimal yearlyPriceInr;
        private int maxBranches = 1;
        private int maxStaffPerBranch = 2;
        private boolean patientMobileAppEnabled = true;
        private boolean doctorPatientChatEnabled = false;
        private boolean xrayDocumentVaultEnabled = false;
        private boolean followupRemindersEnabled = false;
        private boolean staffPermissionsEnabled = false;
        private boolean prioritySupportEnabled = false;
        private List<String> features;
        private boolean popular = false;
        private boolean active = true;
        private int sortOrder = 0;
    }

    @Data
    public static class UpdateAccountStatusRequest {
        @NotBlank
        private String status; // ACTIVE or SUSPENDED
    }

    @Data
    public static class UpdateSettingRequest {
        @NotBlank
        private String settingValue;
        private String description;
    }
}

