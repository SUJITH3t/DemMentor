package com.denmentor.dto.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class AppointmentDtos {

    @Data
    public static class CreateAppointmentRequest {
        @NotNull(message = "Branch ID is required")
        private UUID branchId;

        @NotNull(message = "Patient ID is required")
        private UUID patientId;

        private UUID doctorUserId; // Defaults to org owner doctor if null
        private UUID dentalServiceId;
        private String serviceName;

        @NotNull(message = "Appointment date is required")
        private LocalDate appointmentDate;

        @NotNull(message = "Start time is required")
        private LocalTime startTime;

        private LocalTime endTime; // Auto-calculated from service duration if null
        private String notes;
    }

    @Data
    public static class UpdateAppointmentRequest {
        private UUID branchId;
        private UUID dentalServiceId;
        private String serviceName;
        private LocalDate appointmentDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private String notes;
    }

    @Data
    public static class UpdateAppointmentStatusRequest {
        @NotBlank(message = "Status is required")
        private String status; // PENDING, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW
        private String reason;
    }

    @Data
    @Builder
    public static class AppointmentResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID patientId;
        private String patientName;
        private String patientPhone;
        private UUID doctorUserId;
        private String doctorName;
        private UUID dentalServiceId;
        private String serviceName;
        private LocalDate appointmentDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private String status;
        private String notes;
        private String cancellationReason;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class DashboardSummaryResponse {
        private long todaysAppointmentsCount;
        private long totalPatientsCount;
        private long pendingAppointmentsCount;
        private long completedAppointmentsCount;
        private long upcomingFollowUpsCount;
        private long activeBranchesCount;
        private List<AppointmentResponse> todaysAppointments;
        private List<AppointmentResponse> upcomingAppointments;
        private List<RecentPatientItem> recentPatients;
        private List<RecentActivityItem> recentActivities;
    }

    @Data
    @Builder
    public static class RecentPatientItem {
        private UUID id;
        private String patientCode;
        private String fullName;
        private String phone;
        private String branchName;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class RecentActivityItem {
        private UUID id;
        private String action;
        private String resourceType;
        private String details;
        private Instant createdAt;
    }
}

