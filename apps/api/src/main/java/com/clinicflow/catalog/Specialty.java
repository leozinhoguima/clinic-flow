package com.clinicflow.catalog;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "specialties")
public class Specialty extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(nullable = false, length = 80)
    private String name;

    protected Specialty() {
    }

    public Specialty(UUID id, UUID clinicId, String name) {
        super(id);
        this.clinicId = clinicId;
        this.name = name;
    }

    public UUID getClinicId() { return clinicId; }
    public String getName() { return name; }
}
