package com.denmentor.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AuthDtos {

    @Data
    public static class DoctorRegisterRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Phone number is required")
        private String phone;

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String password;

        @NotBlank(message = "Clinic / Organization name is required")
        private String organizationName;

        private String specialization;
        private String registrationNumber;

        @NotBlank(message = "Main branch name is required")
        private String mainBranchName;

        @NotBlank(message = "Branch address is required")
        private String mainBranchAddress;

        private String city;
        private String state;
    }

    @Data
    public static class PatientRegisterRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Mobile number is required")
        private String phone;

        @NotBlank(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;

        private String clinicCode;
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    public static class RefreshTokenRequest {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Data
    @Builder
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private UserProfileResponse user;
    }

    @Data
    @Builder
    public static class UserProfileResponse {
        private UUID id;
        private String email;
        private String phone;
        private String fullName;
        private String role;
        private String status;
        private String specialization;
        private String registrationNumber;
        private UUID organizationId;
        private String organizationName;
        private String clinicCode;
        private String subscriptionStatus;
        private String activePlanCode;
        private String activePlanName;
        private Map<UUID, Set<String>> branchPermissions;
        private List<BranchSummary> accessibleBranches;
    }

    @Data
    @Builder
    public static class BranchSummary {
        private UUID id;
        private String name;
        private String branchCode;
        private String city;
        private boolean active;
    }
}

