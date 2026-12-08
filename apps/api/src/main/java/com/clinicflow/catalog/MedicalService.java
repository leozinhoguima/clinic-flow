package com.clinicflow.catalog;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Duration;
import java.util.UUID;

/**
 * Serviço ou procedimento oferecido (consulta, exame...).
 * Chamado de MedicalService para não confundir com os @Service do Spring.
 */
@Entity
@Table(name = "services")
public class MedicalService extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "specialty_id", nullable = false)
    private Specialty specialty;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** Preço em centavos: inteiro, sem erro de arredondamento. */
    @Column(name = "price_cents", nullable = false)
    private int priceCents;

    @Column(nullable = false)
    private boolean active = true;

    protected MedicalService() {
    }

    public MedicalService(UUID id, UUID clinicId, Specialty specialty, String name, int durationMinutes, int priceCents) {
        super(id);
        this.clinicId = clinicId;
        this.specialty = specialty;
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.priceCents = priceCents;
    }

    public UUID getClinicId() { return clinicId; }
    public Specialty getSpecialty() { return specialty; }
    public String getName() { return name; }
    public int getDurationMinutes() { return durationMinutes; }
    public Duration getDuration() { return Duration.ofMinutes(durationMinutes); }
    public int getPriceCents() { return priceCents; }
    public boolean isActive() { return active; }
}
