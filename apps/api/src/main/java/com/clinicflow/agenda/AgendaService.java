package com.clinicflow.agenda;

import com.clinicflow.agenda.AgendaDtos.AgendaDayResponse;
import com.clinicflow.agenda.AgendaDtos.AgendaProfessional;
import com.clinicflow.agenda.AgendaDtos.AgendaSlot;
import com.clinicflow.agenda.AgendaDtos.ShiftResponse;
import com.clinicflow.agenda.AgendaDtos.Summary;
import com.clinicflow.appointment.Appointment;
import com.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.clinicflow.appointment.AppointmentRepository;
import com.clinicflow.appointment.AppointmentStatus;
import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.clinic.ClinicDtos.UnitResponse;
import com.clinicflow.clinic.ClinicService;
import com.clinicflow.clinic.Room;
import com.clinicflow.clinic.RoomRepository;
import com.clinicflow.clinic.Unit;
import com.clinicflow.professional.Professional;
import com.clinicflow.professional.ProfessionalRepository;
import com.clinicflow.professional.ProfessionalService;
import com.clinicflow.professional.ScheduleBlock;
import com.clinicflow.professional.ScheduleBlockRepository;
import com.clinicflow.professional.WorkSchedule;
import com.clinicflow.professional.WorkScheduleRepository;
import com.clinicflow.scheduling.AvailabilityCalculator;
import com.clinicflow.scheduling.DayShift;
import com.clinicflow.scheduling.SchedulingService;
import com.clinicflow.scheduling.TimelineEntry;
import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;
import com.clinicflow.shared.web.IdName;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Monta a tela principal: a agenda de uma unidade num dia LOCAL, com um card por
 * profissional e a grade de horários. Busca tudo em poucas queries (jornadas,
 * bloqueios e agendamentos do dia inteiro) e monta a grade em memória com o
 * {@link AvailabilityCalculator}.
 */
@Service
@Transactional(readOnly = true)
public class AgendaService {

    /** Tamanho dos blocos livres na grade. */
    static final Duration GRID_STEP = Duration.ofMinutes(30);

    /** O que aparece na grade: os que ocupam horário + faltas (para o histórico do dia). */
    static final Set<AppointmentStatus> VISIBLE = EnumSet.of(AppointmentStatus.AGENDADO, AppointmentStatus.CONFIRMADO,
            AppointmentStatus.EM_ATENDIMENTO, AppointmentStatus.CONCLUIDO, AppointmentStatus.NAO_COMPARECEU);

    private final ClinicService clinics;
    private final ProfessionalService professionalService;
    private final ProfessionalRepository professionals;
    private final WorkScheduleRepository schedules;
    private final ScheduleBlockRepository blocks;
    private final AppointmentRepository appointments;
    private final RoomRepository rooms;
    private final Clock clock;

    public AgendaService(ClinicService clinics, ProfessionalService professionalService,
                         ProfessionalRepository professionals, WorkScheduleRepository schedules,
                         ScheduleBlockRepository blocks, AppointmentRepository appointments,
                         RoomRepository rooms, Clock clock) {
        this.clinics = clinics;
        this.professionalService = professionalService;
        this.professionals = professionals;
        this.schedules = schedules;
        this.blocks = blocks;
        this.appointments = appointments;
        this.rooms = rooms;
        this.clock = clock;
    }

    /**
     * @param date dia LOCAL da unidade; nulo = "hoje" no fuso da unidade
     */
    public AgendaDayResponse day(UUID clinicId, UUID unitId, LocalDate date, UUID specialtyId) {
        Unit unit = clinics.requireUnit(clinicId, unitId);
        Instant now = clock.instant();
        LocalDate day = date != null ? date : TimeZones.today(now, unit.getZone());
        InstantRange range = TimeZones.dayRange(day, unit.getZone());

        // 1) Jornadas da unidade neste dia da semana, agrupadas por profissional.
        Map<UUID, List<WorkSchedule>> shiftsByProfessional = schedules
                .findByClinicIdAndUnitIdAndDayOfWeek(clinicId, unitId, day.getDayOfWeek().getValue()).stream()
                .collect(Collectors.groupingBy(WorkSchedule::getProfessionalId, LinkedHashMap::new, Collectors.toList()));

        // 2) Agendamentos do dia na unidade (inclui os que atravessam a meia-noite).
        List<Appointment> dayAppointments = appointments.findForUnit(clinicId, unitId, range.start(), range.end(), VISIBLE);
        Map<UUID, List<Appointment>> appointmentsByProfessional = dayAppointments.stream()
                .collect(Collectors.groupingBy(a -> a.getProfessional().getId()));

        // Profissionais = quem tem jornada hoje + quem tem agendamento (mesmo fora da jornada).
        Set<UUID> ids = new LinkedHashSet<>(shiftsByProfessional.keySet());
        ids.addAll(appointmentsByProfessional.keySet());
        List<Professional> list = ids.isEmpty() ? List.of() : professionals.findByClinicIdAndIdIn(clinicId, ids).stream()
                .filter(p -> specialtyId == null || p.getSpecialty().getId().equals(specialtyId))
                .sorted(Comparator.comparing(Professional::getName))
                .toList();
        List<UUID> visibleIds = list.stream().map(Professional::getId).toList();

        // 3) Bloqueios, serviços e salas, cada um numa query só.
        Map<UUID, List<ScheduleBlock>> blocksByProfessional = visibleIds.isEmpty() ? Map.of()
                : blocks.findOverlapping(clinicId, visibleIds, range.start(), range.end()).stream()
                .collect(Collectors.groupingBy(ScheduleBlock::getProfessionalId));
        Map<UUID, List<ServiceResponse>> servicesByProfessional = professionalService.servicesByProfessional(clinicId, visibleIds);
        Set<UUID> roomIds = shiftsByProfessional.values().stream().flatMap(List::stream)
                .map(w -> w.getRoomId().orElse(null)).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomIds.isEmpty() ? Map.of()
                : rooms.findByClinicIdAndIdIn(clinicId, roomIds).stream().collect(Collectors.toMap(Room::getId, Function.identity()));

        List<AgendaProfessional> cards = new ArrayList<>();
        for (Professional p : list) {
            List<WorkSchedule> ws = shiftsByProfessional.getOrDefault(p.getId(), List.of());
            List<DayShift> shifts = SchedulingService.toShifts(ws);
            List<Appointment> apps = appointmentsByProfessional.getOrDefault(p.getId(), List.of());

            Map<UUID, InstantRange> appRanges = new LinkedHashMap<>();
            apps.forEach(a -> appRanges.put(a.getId(), a.getRange()));
            Map<InstantRange, String> blockRanges = new HashMap<>();
            blocksByProfessional.getOrDefault(p.getId(), List.of()).forEach(b -> blockRanges.put(b.toRange(), b.getReason()));

            List<ServiceResponse> services = servicesByProfessional.getOrDefault(p.getId(), List.of());
            Duration minFree = services.stream().map(sv -> Duration.ofMinutes(sv.durationMinutes()))
                    .min(Comparator.naturalOrder()).orElse(AvailabilityCalculator.DEFAULT_MIN_FREE_BLOCK);

            Map<UUID, Appointment> appsById = apps.stream().collect(Collectors.toMap(Appointment::getId, Function.identity()));
            List<AgendaSlot> slots = AvailabilityCalculator
                    .dayTimeline(day, unit.getZone(), shifts, appRanges, blockRanges, GRID_STEP, minFree, now).stream()
                    .map(e -> new AgendaSlot(e.kind(), e.range().start(), e.range().end(), e.label(),
                            e.appointmentId() == null ? null : AppointmentResponse.from(appsById.get(e.appointmentId()), null)))
                    .toList();

            boolean onDuty = AvailabilityCalculator.workingWindows(day, unit.getZone(), shifts).stream()
                    .anyMatch(w -> !now.isBefore(w.start()) && now.isBefore(w.end()));
            IdName room = ws.stream().map(w -> w.getRoomId().orElse(null)).filter(roomsById::containsKey)
                    .findFirst().map(id -> new IdName(id, roomsById.get(id).getName())).orElse(null);
            int free = (int) slots.stream().filter(s -> s.kind() == TimelineEntry.Kind.FREE).count();

            cards.add(new AgendaProfessional(p.getId(), p.getName(), p.getRegistration(),
                    new IdName(p.getSpecialty().getId(), p.getSpecialty().getName()), room,
                    ws.stream().map(w -> new ShiftResponse(w.getStartTime(), w.getEndTime(),
                            w.getBreakStart().orElse(null), w.getBreakEnd().orElse(null))).toList(),
                    services, onDuty, free, slots));
        }

        Summary summary = new Summary(cards.size(),
                (int) cards.stream().filter(AgendaProfessional::onDuty).count(),
                cards.stream().mapToInt(AgendaProfessional::freeSlots).sum(),
                (int) cards.stream().flatMap(c -> c.slots().stream()).filter(s -> s.appointment() != null).count());
        return new AgendaDayResponse(UnitResponse.from(unit), day, range.start(), range.end(), now, summary, cards);
    }
}
