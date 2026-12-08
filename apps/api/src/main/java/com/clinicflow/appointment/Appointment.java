package com.clinicflow.appointment;

import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.clinic.Room;
import com.clinicflow.clinic.Unit;
import com.clinicflow.patient.Patient;
import com.clinicflow.professional.Professional;
import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Agendamento de consulta/procedimento. Início e fim são {@link Instant}
 * (instante absoluto, UTC); o fuso só entra na hora de exibir.
 *
 * <p>As regras de mudança de status ficam na Fase 2; aqui está só o mapeamento.
 */
@Entity
@Table(name = "appointments")
public class Appointment extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_id", nullable = false)
    private Unit unit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professional_id", nullable = false)
    private Professional professional;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private MedicalService service;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_plan_id")
    private InsurancePlan insurancePlan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(length = 1000)
    private String notes;

    @Column(name = "send_reminder", nullable = false)
    private boolean sendReminder;

    @Column(name = "rescheduled_from_id")
    private UUID rescheduledFromId;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "late_cancellation", nullable = false)
    private boolean lateCancellation;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** Concorrência otimista: o UPDATE falha se outra requisição alterou o registro antes. */
    @Version
    @Column(nullable = false)
    private long version;

    protected Appointment() {
    }

    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getClinicId() { return clinicId; }
    public Unit getUnit() { return unit; }
    public Professional getProfessional() { return professional; }
    public Room getRoom() { return room; }
    public Patient getPatient() { return patient; }
    public MedicalService getService() { return service; }
    public InsurancePlan getInsurancePlan() { return insurancePlan; }
    public AppointmentType getType() { return type; }
    public AppointmentStatus getStatus() { return status; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getNotes() { return notes; }
    public boolean isSendReminder() { return sendReminder; }
    public UUID getRescheduledFromId() { return rescheduledFromId; }
    public String getCancellationReason() { return cancellationReason; }
    public Instant getCancelledAt() { return cancelledAt; }
    public boolean isLateCancellation() { return lateCancellation; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
