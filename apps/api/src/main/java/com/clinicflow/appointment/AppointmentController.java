package com.clinicflow.appointment;

import com.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.clinicflow.appointment.AppointmentDtos.CancelRequest;
import com.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.clinicflow.appointment.AppointmentDtos.NotificationResponse;
import com.clinicflow.appointment.AppointmentDtos.RescheduleRequest;
import com.clinicflow.appointment.AppointmentDtos.StatusChangeRequest;
import com.clinicflow.appointment.AppointmentDtos.StatusHistoryResponse;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name = "Agendamentos", description = "Criação, mudanças de status, cancelamento e reagendamento")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um agendamento",
            description = "Valida jornada, intervalo, bloqueios, passado (422) e conflitos de profissional, sala e paciente (409).")
    public AppointmentResponse create(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                      @Valid @RequestBody CreateAppointmentRequest request) {
        return service.create(clinicId, request);
    }

    @GetMapping("/appointments/{id}")
    @Operation(summary = "Detalhe de um agendamento (com as transições de status permitidas)")
    public AppointmentResponse get(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id) {
        return service.get(clinicId, id);
    }

    @GetMapping("/appointments/{id}/history")
    @Operation(summary = "Histórico de status: de/para, quem, quando e por quê")
    public List<StatusHistoryResponse> history(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id) {
        return service.history(clinicId, id);
    }

    @PostMapping("/appointments/{id}/confirm")
    @Operation(summary = "AGENDADO → CONFIRMADO")
    public AppointmentResponse confirm(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                       @Valid @RequestBody(required = false) StatusChangeRequest body) {
        return service.confirm(clinicId, id, reasonOf(body));
    }

    @PostMapping("/appointments/{id}/start")
    @Operation(summary = "AGENDADO/CONFIRMADO → EM_ATENDIMENTO (a partir de 1h antes do horário)")
    public AppointmentResponse start(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                     @Valid @RequestBody(required = false) StatusChangeRequest body) {
        return service.start(clinicId, id, reasonOf(body));
    }

    @PostMapping("/appointments/{id}/complete")
    @Operation(summary = "EM_ATENDIMENTO → CONCLUIDO")
    public AppointmentResponse complete(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                        @Valid @RequestBody(required = false) StatusChangeRequest body) {
        return service.complete(clinicId, id, reasonOf(body));
    }

    @PostMapping("/appointments/{id}/no-show")
    @Operation(summary = "AGENDADO/CONFIRMADO → NAO_COMPARECEU (só depois do horário de início)")
    public AppointmentResponse noShow(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                      @Valid @RequestBody(required = false) StatusChangeRequest body) {
        return service.markNoShow(clinicId, id, reasonOf(body));
    }

    @PostMapping("/appointments/{id}/cancel")
    @Operation(summary = "Cancela (motivo obrigatório). Marca como tardio se dentro do prazo da clínica.")
    public AppointmentResponse cancel(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                      @Valid @RequestBody CancelRequest body) {
        return service.cancel(clinicId, id, body);
    }

    @PostMapping("/appointments/{id}/reschedule")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reagenda: o original vira REAGENDADO e um novo é criado com rescheduledFromId")
    public AppointmentResponse reschedule(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id,
                                          @Valid @RequestBody RescheduleRequest body) {
        return service.reschedule(clinicId, id, body);
    }

    @GetMapping("/notifications")
    @Operation(summary = "Mudanças de status recentes (sino de notificações)")
    public List<NotificationResponse> notifications(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                                    @RequestParam(defaultValue = "15") int limit) {
        return service.recentNotifications(clinicId, Math.clamp(limit, 1, 50));
    }

    private static String reasonOf(StatusChangeRequest body) {
        return body == null ? null : body.reason();
    }
}
