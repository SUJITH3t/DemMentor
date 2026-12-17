package com.denmentor.entity;

import com.denmentor.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "medicines")
public class Medicine extends BaseEntity {

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "generic_name", length = 180)
    private String genericName;

    @Column(name = "default_dosage", length = 80)
    private String defaultDosage;

    @Column(name = "default_frequency", length = 80)
    private String defaultFrequency;

    @Column(name = "default_duration", length = 80)
    private String defaultDuration;

    @Column(name = "instructions")
    private String instructions;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}

