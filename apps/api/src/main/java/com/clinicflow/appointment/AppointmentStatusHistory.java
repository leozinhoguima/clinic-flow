package com.clinicflow.appointment;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Linha de auditoria: quem mudou o status, de qual para qual, quando e por quê. Imutável. */
@Entity
@Table(name = "appointment_status_history")
public class AppointmentStatusHistory extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(name = "appointment_id", nullable = false, updatable = false)
    private UUID appointmentId;

    /** Nulo quando o registro é a criação do agendamento. */
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20, updatable = false)
    private AppointmentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20, updatable = false)
    private AppointmentStatus toStatus;

    @Column(name = "changed_by", nullable = false, length = 120, updatable = false)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 500, updatable = false)
    private String reason;

    protected AppointmentStatusHistory() {
    }

    public AppointmentStatusHistory(UUID clinicId, UUID appointmentId, AppointmentStatus fromStatus,
                                    AppointmentStatus toStatus, String changedBy, Instant changedAt, String reason) {
        this.clinicId = clinicId;
        this.appointmentId = appointmentId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.reason = reason;
    }

    public UUID getClinicId() { return clinicId; }
    public UUID getAppointmentId() { return appointmentId; }
    public AppointmentStatus getFromStatus() { return fromStatus; }
    public AppointmentStatus getToStatus() { return toStatus; }
    public String getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }
    public String getReason() { return reason; }
}
