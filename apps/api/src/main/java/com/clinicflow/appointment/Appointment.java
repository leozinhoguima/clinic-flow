package com.clinicflow.appointment;

import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.clinic.Room;
import com.clinicflow.clinic.Unit;
import com.clinicflow.patient.Patient;
import com.clinicflow.professional.Professional;
import com.clinicflow.shared.error.BusinessRuleException;
import com.clinicflow.shared.persistence.BaseEntity;
import com.clinicflow.shared.time.InstantRange;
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

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Agendamento de consulta/procedimento. Início e fim são {@link Instant}
 * (instante absoluto, UTC); o fuso só entra na hora de exibir.
 *
 * <p>Entidade "rica": o status só muda pelos métodos abaixo (confirm, start,
 * cancel...), que consultam a máquina de estados de {@link AppointmentStatus} e as
 * regras de tempo. Não existe setStatus público, então é impossível "pular" a regra.
 * Cada método devolve um {@link StatusChange} para o service gravar no histórico.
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

    /** Antecedência máxima para iniciar o atendimento antes do horário marcado. */
    static final Duration EARLY_START_TOLERANCE = Duration.ofHours(1);

    /** Uma mudança de status, para registrar no histórico. */
    public record StatusChange(AppointmentStatus from, AppointmentStatus to, String reason) {
    }

    protected Appointment() {
    }

    /**
     * Cria um agendamento novo (status AGENDADO). As validações que dependem do
     * banco (jornada, conflitos, pertencer à clínica) ficam no service; aqui só
     * o que é intrínseco ao próprio agendamento.
     */
    public static Appointment schedule(UUID clinicId, Unit unit, Professional professional, Room room,
                                       Patient patient, MedicalService service, InsurancePlan insurancePlan,
                                       AppointmentType type, Instant startsAt, String notes,
                                       boolean sendReminder, UUID rescheduledFromId) {
        Appointment a = new Appointment();
        a.clinicId = clinicId;
        a.unit = unit;
        a.professional = professional;
        a.room = type == AppointmentType.TELEMEDICINA ? null : room;
        a.patient = patient;
        a.service = service;
        a.insurancePlan = insurancePlan;
        a.type = type;
        a.status = AppointmentStatus.AGENDADO;
        a.startsAt = startsAt;
        a.endsAt = startsAt.plus(service.getDuration());
        a.notes = notes;
        a.sendReminder = sendReminder;
        a.rescheduledFromId = rescheduledFromId;
        return a;
    }

    public StatusChange confirm(Instant now) {
        if (!now.isBefore(startsAt)) {
            throw new BusinessRuleException("Não é possível confirmar uma consulta que já começou.");
        }
        return transitionTo(AppointmentStatus.CONFIRMADO, null);
    }

    public StatusChange start(Instant now) {
        if (now.isBefore(startsAt.minus(EARLY_START_TOLERANCE))) {
            throw new BusinessRuleException("O atendimento só pode ser iniciado a partir de 1 hora antes do horário marcado.");
        }
        return transitionTo(AppointmentStatus.EM_ATENDIMENTO, null);
    }

    public StatusChange complete() {
        return transitionTo(AppointmentStatus.CONCLUIDO, null);
    }

    public StatusChange markNoShow(Instant now) {
        if (now.isBefore(startsAt)) {
            throw new BusinessRuleException("Só é possível registrar falta depois do horário de início da consulta.");
        }
        return transitionTo(AppointmentStatus.NAO_COMPARECEU, null);
    }

    /**
     * Cancela com motivo obrigatório. Se faltar menos que o prazo da clínica,
     * o cancelamento é aceito mas marcado como tardio.
     */
    public StatusChange cancel(String reason, Instant now, CancellationPolicy policy) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Informe o motivo do cancelamento.");
        }
        if (!now.isBefore(startsAt)) {
            throw new BusinessRuleException("Esta consulta já começou. Registre a falta (não compareceu) em vez de cancelar.");
        }
        StatusChange change = transitionTo(AppointmentStatus.CANCELADO, reason.trim());
        this.cancellationReason = reason.trim();
        this.cancelledAt = now;
        this.lateCancellation = policy.isLate(now, startsAt);
        return change;
    }

    /** Marca como REAGENDADO. O novo agendamento é criado pelo service, apontando para este. */
    public StatusChange markRescheduled(String reason) {
        return transitionTo(AppointmentStatus.REAGENDADO, reason);
    }

    public InstantRange getRange() {
        return new InstantRange(startsAt, endsAt);
    }

    private StatusChange transitionTo(AppointmentStatus target, String reason) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(status, target);
        }
        StatusChange change = new StatusChange(status, target, reason);
        this.status = target;
        return change;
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
