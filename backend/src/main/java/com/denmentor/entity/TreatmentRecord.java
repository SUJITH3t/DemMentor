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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "treatment_records")
public class TreatmentRecord extends BaseEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treatment_id")
    private Treatment treatment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_user_id", nullable = false)
    private User doctorUser;

    @Column(name = "treatment_name", nullable = false, length = 150)
    private String treatmentName;

    @Column(name = "treatment_category", nullable = false, length = 100)
    private String treatmentCategory;

    @Column(name = "description")
    private String description;

    @Column(name = "tooth_numbers", length = 120)
    private String toothNumbers;

    @Column(name = "treatment_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal treatmentCost = BigDecimal.ZERO;

    @Column(name = "treatment_date", nullable = false)
    private LocalDate treatmentDate;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PLANNED"; // PLANNED, IN_PROGRESS, COMPLETED, CANCELLED

    @Column(name = "doctor_notes")
    private String doctorNotes;

    @Column(name = "shared_with_patient", nullable = false)
    private boolean sharedWithPatient = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}

