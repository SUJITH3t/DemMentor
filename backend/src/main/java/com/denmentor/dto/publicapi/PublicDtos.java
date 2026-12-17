package com.denmentor.dto.publicapi;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

public class PublicDtos {

    @Data
    public static class ContactRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        private String phone;
        private String clinicName;
        private Integer branchesCount = 1;

        @NotBlank(message = "Message is required")
        private String message;
    }

    @Data
    @Builder
    public static class PlatformInfoResponse {
        private String platformName;
        private String supportEmail;
        private String supportPhone;
        private String gstPercentage;
    }
}

