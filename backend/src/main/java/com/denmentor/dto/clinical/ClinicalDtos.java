package com.denmentor.dto.clinical;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class ClinicalDtos {

    @Data
    public static class UpsertTreatmentCatalogRequest {
        @NotBlank
        private String name;
        @NotBlank
        private String category;
        private String description;
        @NotNull
        @DecimalMin("0.00")
        private BigDecimal defaultCost;
        private boolean custom = true;
        private boolean active = true;
    }

    @Data
    @Builder
    public static class TreatmentCatalogResponse {
        private UUID id;
        private String name;
        private String category;
        private String description;
        private BigDecimal defaultCost;
        private boolean custom;
        private boolean active;
    }

    @Data
    public static class CreateTreatmentRecordRequest {
        @NotNull
        private UUID branchId;
        @NotNull
        private UUID patientId;
        private UUID treatmentId;
        private UUID appointmentId;
        @NotBlank
        private String treatmentName;
        @NotBlank
        private String treatmentCategory;
        private String description;
        private String toothNumbers;
        @NotNull
        @DecimalMin("0.00")
        private BigDecimal treatmentCost;
        @NotNull
        private LocalDate treatmentDate;
        private String status = "PLANNED";
        private String doctorNotes;
        private boolean sharedWithPatient = true;
    }

    @Data
    @Builder
    public static class TreatmentRecordResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID patientId;
        private String patientName;
        private UUID doctorUserId;
        private String doctorName;
        private String treatmentName;
        private String treatmentCategory;
        private String description;
        private String toothNumbers;
        private BigDecimal treatmentCost;
        private LocalDate treatmentDate;
        private String status;
        private String doctorNotes;
        private boolean sharedWithPatient;
        private Instant createdAt;
    }

    @Data
    public static class CreatePrescriptionRequest {
        @NotNull
        private UUID branchId;
        @NotNull
        private UUID patientId;
        private UUID appointmentId;
        private LocalDate prescriptionDate;
        private String diagnosis;
        private String additionalNotes;

        @NotEmpty(message = "At least one medicine is required")
        @Valid
        private List<PrescriptionItemRequest> items;
    }

    @Data
    public static class PrescriptionItemRequest {
        private UUID medicineId;
        @NotBlank
        private String medicineName;
        @NotBlank
        private String dosage;
        @NotBlank
        private String frequency;
        @NotBlank
        private String duration;
        private String instructions;
    }

    @Data
    @Builder
    public static class PrescriptionResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID patientId;
        private String patientName;
        private String doctorName;
        private String prescriptionNumber;
        private LocalDate prescriptionDate;
        private String diagnosis;
        private String additionalNotes;
        private List<PrescriptionItemResponse> items;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class PrescriptionItemResponse {
        private UUID id;
        private String medicineName;
        private String dosage;
        private String frequency;
        private String duration;
        private String instructions;
    }

    @Data
    @Builder
    public static class MedicineResponse {
        private UUID id;
        private String name;
        private String genericName;
        private String defaultDosage;
        private String defaultFrequency;
        private String defaultDuration;
        private String instructions;
    }

    @Data
    public static class CreateFollowUpRequest {
        @NotNull
        private UUID branchId;
        @NotNull
        private UUID patientId;
        private UUID treatmentRecordId;
        @NotNull
        private LocalDate followUpDate;
        @NotBlank
        private String instructions;
    }

    @Data
    @Builder
    public static class FollowUpResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID patientId;
        private String patientName;
        private String patientPhone;
        private UUID treatmentRecordId;
        private String treatmentName;
        private String doctorName;
        private LocalDate followUpDate;
        private String instructions;
        private String status;
        private boolean reminderSent;
        private Instant completedAt;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class DocumentResponse {
        private UUID id;
        private UUID branchId;
        private UUID patientId;
        private UUID treatmentRecordId;
        private String documentCategory;
        private String title;
        private String originalFileName;
        private String contentType;
        private long fileSizeBytes;
        private String notes;
        private boolean sharedWithPatient;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class XrayResponse {
        private UUID id;
        private UUID branchId;
        private UUID patientId;
        private UUID treatmentRecordId;
        private String xrayType;
        private String toothNumbers;
        private String title;
        private String originalFileName;
        private String contentType;
        private long fileSizeBytes;
        private String findings;
        private LocalDate takenAt;
        private boolean sharedWithPatient;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class ChatConversationResponse {
        private UUID id;
        private UUID organizationId;
        private String organizationName;
        private UUID branchId;
        private UUID patientId;
        private String patientName;
        private UUID doctorUserId;
        private String doctorName;
        private Instant lastMessageAt;
        private String lastMessagePreview;
    }

    @Data
    public static class SendChatMessageRequest {
        @NotNull
        private UUID conversationId;
        private String content;
    }

    @Data
    @Builder
    public static class ChatMessageResponse {
        private UUID id;
        private UUID conversationId;
        private UUID senderUserId;
        private String senderName;
        private String senderRole;
        private String messageType;
        private String content;
        private boolean hasAttachment;
        private String attachmentContentType;
        private boolean read;
        private Instant readAt;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class NotificationResponse {
        private UUID id;
        private String type;
        private String title;
        private String body;
        private UUID referenceId;
        private boolean read;
        private Instant createdAt;
    }
}

