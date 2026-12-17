package com.denmentor.dto.patientportal;

import com.denmentor.dto.branch.BranchDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class PatientPortalDtos {

    @Data
    public static class ConnectClinicRequest {
        @NotBlank(message = "Clinic invitation code is required")
        private String clinicCode;
        private UUID preferredBranchId;
    }

    @Data
    @Builder
    public static class ConnectedClinicResponse {
        private UUID linkId;
        private UUID organizationId;
        private String organizationName;
        private String clinicCode;
        private String doctorName;
        private String doctorSpecialization;
        private String clinicPhone;
        private String clinicEmail;
        private UUID patientId;
        private String patientCode;
        private Instant connectedAt;
        private List<BranchDtos.BranchResponse> branches;
    }

    @Data
    public static class PatientBookAppointmentRequest {
        @NotNull(message = "Organization ID is required")
        private UUID organizationId;

        @NotNull(message = "Branch ID is required")
        private UUID branchId;

        private UUID dentalServiceId;
        private String serviceName;

        @NotNull(message = "Appointment date is required")
        private LocalDate appointmentDate;

        @NotNull(message = "Start time is required")
        private LocalTime startTime;

        private String notes;
    }

    @Data
    public static class PatientRescheduleRequest {
        @NotNull(message = "Appointment date is required")
        private LocalDate appointmentDate;

        @NotNull(message = "Start time is required")
        private LocalTime startTime;

        private String reason;
    }

    @Data
    public static class UpdatePatientProfileRequest {
        private String fullName;
        private String phone;
        private LocalDate dateOfBirth;
        private String gender;
        private String address;
    }

    @Data
    public static class RegisterDeviceTokenRequest {
        @NotBlank(message = "Device token is required")
        private String deviceToken;
        private String platform = "ANDROID";
    }
}

