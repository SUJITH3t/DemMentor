package com.denmentor.dto.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class PatientDtos {

    @Data
    public static class UpsertPatientRequest {
        private UUID primaryBranchId;

        @NotBlank(message = "Patient name is required")
        private String fullName;

        @NotBlank(message = "Phone number is required")
        private String phone;

        private String email;
        private LocalDate dateOfBirth;
        private Integer age;
        private String gender;
        private String bloodGroup;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String notes;
    }

    @Data
    @Builder
    public static class PatientSummaryResponse {
        private UUID id;
        private UUID organizationId;
        private UUID primaryBranchId;
        private String primaryBranchName;
        private String patientCode;
        private String fullName;
        private String phone;
        private String email;
        private LocalDate dateOfBirth;
        private Integer age;
        private String gender;
        private String bloodGroup;
        private boolean linkedToMobileApp;
        private Instant createdAt;
    }

    @Data
    public static class UpsertMedicalHistoryRequest {
        private String allergies;
        private String currentMedications;
        private String medicalConditions;
        private String bloodPressure;
        private boolean diabetes;
        private boolean heartDisease;
        private boolean bleedingDisorder;
        private boolean pregnantOrNursing;
        private String smokingStatus;
        private String additionalNotes;
    }

    @Data
    @Builder
    public static class MedicalHistoryResponse {
        private UUID id;
        private String allergies;
        private String currentMedications;
        private String medicalConditions;
        private String bloodPressure;
        private boolean diabetes;
        private boolean heartDisease;
        private boolean bleedingDisorder;
        private boolean pregnantOrNursing;
        private String smokingStatus;
        private String additionalNotes;
        private Instant updatedAt;
    }

    @Data
    public static class CreateDentalHistoryRequest {
        @NotNull(message = "Branch ID is required")
        private UUID branchId;

        @NotNull(message = "Visit date is required")
        private LocalDate visitDate;

        @NotBlank(message = "Chief complaint is required")
        private String chiefComplaint;

        private String toothNumbers;
        private String toothConditionNotes;
        private String examinationNotes;
        private String previousDentalProblems;
        private String previousTreatmentsSummary;
        private String treatmentPerformed;
        private String followUpDetails;
        private boolean sharedWithPatient = true;
    }

    @Data
    @Builder
    public static class DentalHistoryResponse {
        private UUID id;
        private UUID branchId;
        private String branchName;
        private UUID patientId;
        private String recordedByDoctorName;
        private LocalDate visitDate;
        private String chiefComplaint;
        private String toothNumbers;
        private String toothConditionNotes;
        private String examinationNotes;
        private String previousDentalProblems;
        private String previousTreatmentsSummary;
        private String treatmentPerformed;
        private String followUpDetails;
        private boolean sharedWithPatient;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class PatientFullProfileResponse {
        private PatientSummaryResponse patient;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String notes;
        private MedicalHistoryResponse medicalHistory;
        private List<DentalHistoryResponse> dentalHistory;
    }
}

