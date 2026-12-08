package com.clinicflow.clinic;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.ZoneId;
import java.util.UUID;

/** Unidade física de uma clínica. Cada unidade tem o próprio fuso horário. */
@Entity
@Table(name = "units")
public class Unit extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 2)
    private String state;

    /** Fuso IANA, ex.: America/Sao_Paulo. Guardado como texto, exposto como {@link ZoneId}. */
    @Column(nullable = false, length = 60)
    private String timezone;

    protected Unit() {
    }

    public Unit(UUID id, UUID clinicId, String name, String city, String state, ZoneId zone) {
        super(id);
        this.clinicId = clinicId;
        this.name = name;
        this.city = city;
        this.state = state;
        this.timezone = zone.getId();
    }

    public UUID getClinicId() { return clinicId; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public ZoneId getZone() { return ZoneId.of(timezone); }
}
