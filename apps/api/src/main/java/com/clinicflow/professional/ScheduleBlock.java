package com.clinicflow.professional;

import com.clinicflow.shared.persistence.BaseEntity;
import com.clinicflow.shared.time.InstantRange;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Bloqueio pontual da agenda (férias, folga, congresso), em instantes UTC. */
@Entity
@Table(name = "schedule_blocks")
public class ScheduleBlock extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(name = "professional_id", nullable = false)
    private UUID professionalId;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(nullable = false, length = 120)
    private String reason;

    protected ScheduleBlock() {
    }

    public ScheduleBlock(UUID clinicId, UUID professionalId, Instant startsAt, Instant endsAt, String reason) {
        this.clinicId = clinicId;
        this.professionalId = professionalId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason;
    }

    public UUID getClinicId() { return clinicId; }
    public UUID getProfessionalId() { return professionalId; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getReason() { return reason; }

    public InstantRange toRange() {
        return new InstantRange(startsAt, endsAt);
    }
}
