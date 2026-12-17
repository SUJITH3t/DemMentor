package com.denmentor.dto.branch;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class BranchDtos {

    @Data
    public static class UpsertBranchRequest {
        @NotBlank(message = "Branch name is required")
        private String name;

        private String branchCode;

        @NotBlank(message = "Address is required")
        private String address;

        private String city;
        private String state;
        private String postalCode;

        @NotBlank(message = "Phone is required")
        private String phone;

        @Email
        private String email;

        private LocalTime openingTime = LocalTime.of(9, 0);
        private LocalTime closingTime = LocalTime.of(20, 0);
        private String workingDays = "MON,TUE,WED,THU,FRI,SAT";
        private String availableDoctors;
        private boolean active = true;
    }

    @Data
    @Builder
    public static class BranchResponse {
        private UUID id;
        private UUID organizationId;
        private String name;
        private String branchCode;
        private String address;
        private String city;
        private String state;
        private String postalCode;
        private String phone;
        private String email;
        private LocalTime openingTime;
        private LocalTime closingTime;
        private String workingDays;
        private String availableDoctors;
        private boolean active;
        private Instant createdAt;
    }

    @Data
    public static class CreateStaffRequest {
        @NotNull(message = "Branch ID is required")
        private UUID branchId;

        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        private String phone;

        @NotBlank(message = "Initial password is required")
        private String password;

        private String designation = "Front Desk";
        private List<String> permissions;
    }

    @Data
    public static class UpdateStaffPermissionsRequest {
        private String designation;
        private List<String> permissions;
        private Boolean active;
    }

    @Data
    @Builder
    public static class BranchStaffResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID userId;
        private String fullName;
        private String email;
        private String phone;
        private String designation;
        private List<String> permissions;
        private boolean active;
        private Instant createdAt;
    }

    @Data
    public static class UpsertDentalServiceRequest {
        @NotBlank(message = "Service name is required")
        private String name;

        @NotBlank(message = "Category is required")
        private String category;

        private String description;

        @NotNull
        @DecimalMin("0.00")
        private BigDecimal defaultPrice;

        @Min(5)
        private int durationMinutes = 30;

        private boolean active = true;
    }

    @Data
    @Builder
    public static class DentalServiceResponse {
        private UUID id;
        private String name;
        private String category;
        private String description;
        private BigDecimal defaultPrice;
        private int durationMinutes;
        private boolean active;
    }

    @Data
    public static class UpsertBranchServiceRequest {
        @NotNull
        private UUID dentalServiceId;

        @NotNull
        @DecimalMin("0.00")
        private BigDecimal price;

        @Min(5)
        private int durationMinutes = 30;

        private boolean available = true;
    }

    @Data
    @Builder
    public static class BranchServiceResponse {
        private UUID id;
        private UUID branchId;
        private UUID dentalServiceId;
        private String serviceName;
        private String category;
        private BigDecimal price;
        private int durationMinutes;
        private boolean available;
    }
}

