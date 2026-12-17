package com.denmentor.entity;

import com.denmentor.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "patient_dental_history")
public class PatientDentalHistory extends BaseEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by_user_id", nullable = false)
    private User recordedByUser;

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @Column(name = "chief_complaint", nullable = false)
    private String chiefComplaint;

    @Column(name = "tooth_numbers", length = 120)
    private String toothNumbers;

    @Column(name = "tooth_condition_notes")
    private String toothConditionNotes;

    @Column(name = "examination_notes")
    private String examinationNotes;

    @Column(name = "previous_dental_problems")
    private String previousDentalProblems;

    @Column(name = "previous_treatments_summary")
    private String previousTreatmentsSummary;

    @Column(name = "treatment_performed")
    private String treatmentPerformed;

    @Column(name = "follow_up_details")
    private String followUpDetails;

    @Column(name = "shared_with_patient", nullable = false)
    private boolean sharedWithPatient = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}

