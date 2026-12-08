package com.clinicflow.appointment;

import com.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.clinicflow.appointment.AppointmentDtos.CancelRequest;
import com.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.clinicflow.appointment.AppointmentDtos.NotificationResponse;
import com.clinicflow.appointment.AppointmentDtos.RescheduleRequest;
import com.clinicflow.appointment.AppointmentDtos.StatusHistoryResponse;
import com.clinicflow.appointment.Appointment.StatusChange;
import com.clinicflow.catalog.CatalogService;
import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.clinic.Clinic;
import com.clinicflow.clinic.ClinicService;
import com.clinicflow.clinic.Room;
import com.clinicflow.clinic.RoomRepository;
import com.clinicflow.clinic.Unit;
import com.clinicflow.patient.Patient;
import com.clinicflow.patient.PatientService;
import com.clinicflow.professional.Professional;
import com.clinicflow.professional.ProfessionalService;
import com.clinicflow.scheduling.SchedulingService;
import com.clinicflow.shared.config.ClinicflowProperties;
import com.clinicflow.shared.error.BusinessRuleException;
import com.clinicflow.shared.error.ConflictException;
import com.clinicflow.shared.error.NotFoundException;
import com.clinicflow.shared.time.InstantRange;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Casos de uso de agendamento. Orquestra: busca os dados (sempre filtrando pela
 * clínica), aplica as regras (que moram na entidade, na máquina de estados e no
 * calculador de disponibilidade) e registra o histórico.
 *
 * <p>@Transactional: cada método público roda numa transação. Se qualquer passo
 * lançar exceção, tudo é desfeito (rollback), como um "queryRunner.startTransaction()".
 */
@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final AppointmentStatusHistoryRepository history;
    private final RoomRepository rooms;
    private final ClinicService clinics;
    private final ProfessionalService professionals;
    private final PatientService patients;
    private final CatalogService catalog;
    private final SchedulingService scheduling;
    private final ClinicflowProperties properties;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, AppointmentStatusHistoryRepository history,
                              RoomRepository rooms, ClinicService clinics, ProfessionalService professionals,
                              PatientService patients, CatalogService catalog, SchedulingService scheduling,
                              ClinicflowProperties properties, Clock clock) {
        this.appointments = appointments;
        this.history = history;
        this.rooms = rooms;
        this.clinics = clinics;
        this.professionals = professionals;
        this.patients = patients;
        this.catalog = catalog;
        this.scheduling = scheduling;
        this.properties = properties;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ leitura

    @Transactional(readOnly = true)
    public AppointmentResponse get(UUID clinicId, UUID id) {
        return toResponse(require(clinicId, id));
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> history(UUID clinicId, UUID id) {
        require(clinicId, id);
        return history.findByClinicIdAndAppointmentIdOrderByChangedAtAsc(clinicId, id).stream()
                .map(StatusHistoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> recentNotifications(UUID clinicId, int limit) {
        List<AppointmentStatusHistory> recent = history.findByClinicIdOrderByChangedAtDesc(clinicId, Limit.of(limit));
        Map<UUID, Appointment> byId = appointments
                .findByClinicIdAndIdIn(clinicId, recent.stream().map(AppointmentStatusHistory::getAppointmentId).toList())
                .stream().collect(Collectors.toMap(Appointment::getId, Function.identity()));
        return recent.stream()
                .filter(h -> byId.containsKey(h.getAppointmentId()))
                .map(h -> {
                    Appointment a = byId.get(h.getAppointmentId());
                    return new NotificationResponse(h.getId(), a.getId(), a.getPatient().getName(),
                            a.getProfessional().getName(), h.getFromStatus(), h.getToStatus(), h.getChangedBy(),
                            h.getChangedAt(), h.getReason(), a.getStartsAt(), a.getUnit().getZone().getId(),
                            h.getToStatus() == AppointmentStatus.CANCELADO && a.isLateCancellation());
                }).toList();
    }

    // ------------------------------------------------------------------ criação

    public AppointmentResponse create(UUID clinicId, CreateAppointmentRequest request) {
        Appointment created = book(clinicId, new Booking(request.unitId(), request.professionalId(), request.patientId(),
                request.serviceId(), request.type(), request.startsAt(), request.insurancePlanId(),
                request.notes(), request.sendReminder(), null), "Agendamento criado");
        return toResponse(created);
    }

    /** Dados para criar um agendamento (vindo do POST ou de um reagendamento). */
    record Booking(UUID unitId, UUID professionalId, UUID patientId, UUID serviceId, AppointmentType type,
                   Instant startsAt, UUID insurancePlanId, String notes, boolean sendReminder,
                   UUID rescheduledFromId) {
    }

    private Appointment book(UUID clinicId, Booking b, String historyReason) {
        // 1) Tudo precisa existir E pertencer à clínica do cabeçalho (senão 404).
        Unit unit = clinics.requireUnit(clinicId, b.unitId());
        Professional professional = professionals.requireProfessional(clinicId, b.professionalId());
        Patient patient = patients.requirePatient(clinicId, b.patientId());
        MedicalService service = catalog.requireService(clinicId, b.serviceId());
        InsurancePlan plan = catalog.findInsurancePlanOrNull(clinicId, b.insurancePlanId());

        // 2) O profissional precisa realizar o serviço.
        if (!professionals.offersService(clinicId, professional.getId(), service.getId())) {
            throw new BusinessRuleException("O profissional não realiza este serviço.");
        }

        // 3) Passado, jornada, intervalo e bloqueios (422). Devolve a sala da jornada.
        InstantRange range = InstantRange.of(b.startsAt(), service.getDuration());
        Optional<UUID> roomId = scheduling.validateWithinSchedule(clinicId, unit, professional.getId(), range);
        Room room = b.type() == AppointmentType.TELEMEDICINA ? null
                : roomId.flatMap(id -> rooms.findByIdAndClinicId(id, clinicId)).orElse(null);

        // 4) Conflitos (409). Checagem "amigável"; a garantia final é a constraint do banco.
        if (appointments.professionalHasOverlap(clinicId, professional.getId(), range.start(), range.end())) {
            throw new ConflictException("O profissional já tem um agendamento que se sobrepõe a esse horário.");
        }
        if (room != null && appointments.roomHasOverlap(clinicId, room.getId(), range.start(), range.end())) {
            throw new ConflictException("A sala " + room.getName() + " já está ocupada nesse horário.");
        }
        if (appointments.patientHasOverlap(clinicId, patient.getId(), range.start(), range.end())) {
            throw new ConflictException("O paciente já tem outra consulta nesse horário.");
        }

        Appointment appointment = Appointment.schedule(clinicId, unit, professional, room, patient, service, plan,
                b.type(), b.startsAt(), blankToNull(b.notes()), b.sendReminder(), b.rescheduledFromId());
        // saveAndFlush envia o INSERT agora: se outra requisição gravou o mesmo
        // horário um instante antes, a constraint de exclusão dispara aqui e o
        // ApiExceptionHandler responde 409.
        appointments.saveAndFlush(appointment);
        record(clinicId, appointment.getId(), new StatusChange(null, AppointmentStatus.AGENDADO, historyReason));
        return appointment;
    }

    // ------------------------------------------------------------------ mudanças de status

    public AppointmentResponse confirm(UUID clinicId, UUID id, String note) {
        Appointment a = require(clinicId, id);
        return apply(clinicId, a, withNote(a.confirm(now()), note));
    }

    public AppointmentResponse start(UUID clinicId, UUID id, String note) {
        Appointment a = require(clinicId, id);
        return apply(clinicId, a, withNote(a.start(now()), note));
    }

    public AppointmentResponse complete(UUID clinicId, UUID id, String note) {
        Appointment a = require(clinicId, id);
        return apply(clinicId, a, withNote(a.complete(), note));
    }

    public AppointmentResponse markNoShow(UUID clinicId, UUID id, String note) {
        Appointment a = require(clinicId, id);
        return apply(clinicId, a, withNote(a.markNoShow(now()), note));
    }

    public AppointmentResponse cancel(UUID clinicId, UUID id, CancelRequest request) {
        Appointment a = require(clinicId, id);
        Clinic clinic = clinics.requireClinic(clinicId);
        StatusChange change = a.cancel(request.reason(), now(), new CancellationPolicy(clinic.getCancellationMinHours()));
        return apply(clinicId, a, change);
    }

    /**
     * Reagendar = marcar o original como REAGENDADO + criar um novo ligado a ele.
     *
     * <p>A ordem importa: o original é gravado (flush) ANTES de inserir o novo.
     * Como a constraint de exclusão ignora status REAGENDADO, o novo horário pode
     * até se sobrepor ao antigo (ex.: empurrar a consulta 15 minutos). Se a
     * criação falhar, a transação inteira volta e o original continua intacto.
     */
    public AppointmentResponse reschedule(UUID clinicId, UUID id, RescheduleRequest request) {
        Appointment original = require(clinicId, id);
        String reason = blankToNull(request.reason());
        StatusChange change = original.markRescheduled(reason == null ? "Reagendado" : reason);
        appointments.saveAndFlush(original);
        record(clinicId, original.getId(), change);

        UUID professionalId = request.professionalId() != null ? request.professionalId() : original.getProfessional().getId();
        Appointment created = book(clinicId, new Booking(original.getUnit().getId(), professionalId,
                original.getPatient().getId(), original.getService().getId(), original.getType(), request.startsAt(),
                original.getInsurancePlan() == null ? null : original.getInsurancePlan().getId(),
                original.getNotes(), original.isSendReminder(), original.getId()), "Reagendamento");
        return toResponse(created);
    }

    // ------------------------------------------------------------------ utilitários

    private AppointmentResponse apply(UUID clinicId, Appointment appointment, StatusChange change) {
        appointments.saveAndFlush(appointment);
        record(clinicId, appointment.getId(), change);
        return toResponse(appointment);
    }

    private void record(UUID clinicId, UUID appointmentId, StatusChange change) {
        history.save(new AppointmentStatusHistory(clinicId, appointmentId, change.from(), change.to(),
                properties.demo().displayName(), now(), change.reason()));
    }

    private Appointment require(UUID clinicId, UUID id) {
        return appointments.findByIdAndClinicId(id, clinicId)
                .orElseThrow(() -> new NotFoundException("Agendamento não encontrado nesta clínica."));
    }

    private AppointmentResponse toResponse(Appointment a) {
        UUID next = appointments.findFirstByClinicIdAndRescheduledFromId(a.getClinicId(), a.getId())
                .map(Appointment::getId).orElse(null);
        return AppointmentResponse.from(a, next);
    }

    private static StatusChange withNote(StatusChange change, String note) {
        String n = blankToNull(note);
        return n == null ? change : new StatusChange(change.from(), change.to(), n);
    }

    private Instant now() {
        return clock.instant();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
