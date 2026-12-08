package com.clinicflow.appointment;

import com.clinicflow.shared.cpf.Cpf;
import com.clinicflow.shared.web.IdName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class AppointmentDtos {

    private AppointmentDtos() {
    }

    public record PatientSummary(UUID id, String name, String cpfMasked) {
    }

    public record ProfessionalSummary(UUID id, String name, String registration) {
    }

    public record ServiceSummary(UUID id, String name, int durationMinutes, int priceCents) {
    }

    /**
     * Agendamento completo. {@code startsAt}/{@code endsAt} em UTC e {@code timezone}
     * da unidade para a interface converter. {@code allowedTransitions} diz quais
     * botões de ação mostrar, sem o front precisar conhecer a máquina de estados.
     */
    public record AppointmentResponse(
            UUID id, UUID unitId, String timezone,
            ProfessionalSummary professional, PatientSummary patient, ServiceSummary service,
            IdName room, IdName insurancePlan,
            AppointmentType type, AppointmentStatus status,
            Instant startsAt, Instant endsAt,
            String notes, boolean sendReminder,
            UUID rescheduledFromId, UUID rescheduledToId,
            String cancellationReason, Instant cancelledAt, boolean lateCancellation,
            Set<AppointmentStatus> allowedTransitions,
            Instant createdAt) {

        public static AppointmentResponse from(Appointment a, UUID rescheduledToId) {
            var p = a.getProfessional();
            var pt = a.getPatient();
            var s = a.getService();
            return new AppointmentResponse(
                    a.getId(), a.getUnit().getId(), a.getUnit().getZone().getId(),
                    new ProfessionalSummary(p.getId(), p.getName(), p.getRegistration()),
                    new PatientSummary(pt.getId(), pt.getName(), Cpf.mask(pt.getCpf())),
                    new ServiceSummary(s.getId(), s.getName(), s.getDurationMinutes(), s.getPriceCents()),
                    a.getRoom() == null ? null : new IdName(a.getRoom().getId(), a.getRoom().getName()),
                    a.getInsurancePlan() == null ? null : new IdName(a.getInsurancePlan().getId(), a.getInsurancePlan().getName()),
                    a.getType(), a.getStatus(), a.getStartsAt(), a.getEndsAt(),
                    a.getNotes(), a.isSendReminder(),
                    a.getRescheduledFromId(), rescheduledToId,
                    a.getCancellationReason(), a.getCancelledAt(), a.isLateCancellation(),
                    a.getStatus().allowedTransitions(),
                    a.getCreatedAt());
        }
    }

    public record CreateAppointmentRequest(
            @NotNull(message = "Informe a unidade") UUID unitId,
            @NotNull(message = "Informe o profissional") UUID professionalId,
            @NotNull(message = "Informe o paciente") UUID patientId,
            @NotNull(message = "Informe o serviço") UUID serviceId,
            @NotNull(message = "Informe o tipo de atendimento") AppointmentType type,
            @Schema(description = "Início em UTC (ISO-8601)", example = "2026-12-09T13:00:00Z")
            @NotNull(message = "Informe a data e hora") Instant startsAt,
            @Schema(description = "Vazio = particular") UUID insurancePlanId,
            @Size(max = 1000, message = "Observações com no máximo 1000 caracteres") String notes,
            boolean sendReminder) {
    }

    /** Corpo opcional das ações simples (confirmar, iniciar, concluir, falta). */
    public record StatusChangeRequest(
            @Size(max = 500, message = "Observação com no máximo 500 caracteres") String reason) {
    }

    public record CancelRequest(
            @NotBlank(message = "Informe o motivo do cancelamento")
            @Size(max = 500, message = "Motivo com no máximo 500 caracteres") String reason) {
    }

    public record RescheduleRequest(
            @Schema(description = "Novo início em UTC (ISO-8601)")
            @NotNull(message = "Informe a nova data e hora") Instant startsAt,
            @Schema(description = "Opcional: outro profissional (precisa realizar o mesmo serviço)")
            UUID professionalId,
            @Size(max = 500, message = "Motivo com no máximo 500 caracteres") String reason) {
    }

    public record StatusHistoryResponse(AppointmentStatus fromStatus, AppointmentStatus toStatus,
                                        String changedBy, Instant changedAt, String reason) {
        public static StatusHistoryResponse from(AppointmentStatusHistory h) {
            return new StatusHistoryResponse(h.getFromStatus(), h.getToStatus(), h.getChangedBy(),
                    h.getChangedAt(), h.getReason());
        }
    }

    /** Item do sino de notificações: uma mudança de status recente. */
    public record NotificationResponse(UUID id, UUID appointmentId, String patientName, String professionalName,
                                       AppointmentStatus fromStatus, AppointmentStatus toStatus,
                                       String changedBy, Instant changedAt, String reason,
                                       Instant appointmentStartsAt, String timezone, boolean lateCancellation) {
    }
}
