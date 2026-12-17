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

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "patient_medical_history")
public class PatientMedicalHistory extends BaseEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, unique = true)
    private Patient patient;

    @Column(name = "allergies")
    private String allergies;

    @Column(name = "current_medications")
    private String currentMedications;

    @Column(name = "medical_conditions")
    private String medicalConditions;

    @Column(name = "blood_pressure", length = 40)
    private String bloodPressure;

    @Column(name = "diabetes", nullable = false)
    private boolean diabetes = false;

    @Column(name = "heart_disease", nullable = false)
    private boolean heartDisease = false;

    @Column(name = "bleeding_disorder", nullable = false)
    private boolean bleedingDisorder = false;

    @Column(name = "pregnant_or_nursing", nullable = false)
    private boolean pregnantOrNursing = false;

    @Column(name = "smoking_status", length = 60)
    private String smokingStatus;

    @Column(name = "additional_notes")
    private String additionalNotes;

    @Column(name = "updated_by_user_id")
    private UUID updatedByUserId;
}

