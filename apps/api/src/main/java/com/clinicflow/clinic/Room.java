package com.clinicflow.clinic;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/** Sala / consultório de uma unidade. */
@Entity
@Table(name = "rooms")
public class Room extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(name = "unit_id", nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, length = 60)
    private String name;

    protected Room() {
    }

    public Room(UUID id, UUID clinicId, UUID unitId, String name) {
        super(id);
        this.clinicId = clinicId;
        this.unitId = unitId;
        this.name = name;
    }

    public UUID getClinicId() { return clinicId; }
    public UUID getUnitId() { return unitId; }
    public String getName() { return name; }
}
