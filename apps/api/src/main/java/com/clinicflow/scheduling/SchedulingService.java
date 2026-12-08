package com.clinicflow.scheduling;

import com.clinicflow.appointment.Appointment;
import com.clinicflow.appointment.AppointmentRepository;
import com.clinicflow.appointment.AppointmentStatus;
import com.clinicflow.catalog.CatalogService;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.clinic.ClinicService;
import com.clinicflow.clinic.Unit;
import com.clinicflow.professional.ProfessionalService;
import com.clinicflow.professional.ScheduleBlock;
import com.clinicflow.professional.ScheduleBlockRepository;
import com.clinicflow.professional.WorkSchedule;
import com.clinicflow.professional.WorkScheduleRepository;
import com.clinicflow.scheduling.SchedulingDtos.AvailabilityResponse;
import com.clinicflow.scheduling.SchedulingDtos.SlotResponse;
import com.clinicflow.shared.error.BusinessRuleException;
import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ponte entre o banco e o {@link AvailabilityCalculator} (puro): busca jornada,
 * bloqueios e agendamentos, converte para os tipos simples e pede o cálculo.
 */
@Service
@Transactional(readOnly = true)
public class SchedulingService {

    /** De quanto em quanto tempo oferecemos um horário de início no painel de agendamento. */
    static final Duration AVAILABILITY_STEP = Duration.ofMinutes(15);

    private final WorkScheduleRepository schedules;
    private final ScheduleBlockRepository blocks;
    private final AppointmentRepository appointments;
    private final ClinicService clinics;
    private final ProfessionalService professionals;
    private final CatalogService catalog;
    private final Clock clock;

    public SchedulingService(WorkScheduleRepository schedules, ScheduleBlockRepository blocks,
                             AppointmentRepository appointments, ClinicService clinics,
                             ProfessionalService professionals, CatalogService catalog, Clock clock) {
        this.schedules = schedules;
        this.blocks = blocks;
        this.appointments = appointments;
        this.clinics = clinics;
        this.professionals = professionals;
        this.catalog = catalog;
        this.clock = clock;
    }

    /** Horários livres de um profissional para um serviço, num dia LOCAL da unidade. */
    public AvailabilityResponse availability(UUID clinicId, UUID professionalId, UUID unitId, UUID serviceId, LocalDate date) {
        Unit unit = clinics.requireUnit(clinicId, unitId);
        professionals.requireProfessional(clinicId, professionalId);
        MedicalService service = catalog.requireService(clinicId, serviceId);
        if (!professionals.offersService(clinicId, professionalId, serviceId)) {
            throw new BusinessRuleException("O profissional não realiza este serviço.");
        }
        InstantRange day = TimeZones.dayRange(date, unit.getZone());
        List<DayShift> shifts = toShifts(shiftsOf(clinicId, professionalId, unitId, date));

        List<InstantRange> busy = new ArrayList<>(occupiedRanges(clinicId, professionalId, day));
        busy.addAll(blockRanges(clinicId, professionalId, day));

        List<SlotResponse> slots = AvailabilityCalculator
                .freeSlots(date, unit.getZone(), shifts, busy, service.getDuration(), AVAILABILITY_STEP, clock.instant())
                .stream().map(r -> new SlotResponse(r.start(), r.end())).toList();
        return new AvailabilityResponse(professionalId, unitId, serviceId, date, unit.getZone().getId(),
                service.getDurationMinutes(), slots);
    }

    /**
     * Valida jornada, intervalo, bloqueios e passado para um novo agendamento.
     * Devolve a sala da jornada correspondente (se houver).
     *
     * @throws BusinessRuleException (422) com a mensagem do problema encontrado
     */
    public Optional<UUID> validateWithinSchedule(UUID clinicId, Unit unit, UUID professionalId, InstantRange requested) {
        LocalDate localDate = TimeZones.toLocalDate(requested.start(), unit.getZone());
        List<WorkSchedule> dayShifts = shiftsOf(clinicId, professionalId, unit.getId(), localDate);
        List<InstantRange> blockList = blockRanges(clinicId, professionalId, requested);

        AvailabilityCalculator.checkBookable(requested, unit.getZone(), toShifts(dayShifts), blockList, clock.instant())
                .ifPresent(problem -> {
                    throw new BusinessRuleException(problem.message());
                });

        // Sala: a da jornada em que o horário se encaixa.
        return dayShifts.stream()
                .filter(w -> new InstantRange(TimeZones.toInstant(localDate, w.getStartTime(), unit.getZone()),
                        TimeZones.toInstant(localDate, w.getEndTime(), unit.getZone())).contains(requested))
                .findFirst()
                .flatMap(WorkSchedule::getRoomId);
    }

    public List<WorkSchedule> shiftsOf(UUID clinicId, UUID professionalId, UUID unitId, LocalDate date) {
        return schedules.findByClinicIdAndProfessionalIdAndUnitIdAndDayOfWeek(
                clinicId, professionalId, unitId, date.getDayOfWeek().getValue());
    }

    public static List<DayShift> toShifts(List<WorkSchedule> schedules) {
        return schedules.stream()
                .map(w -> new DayShift(w.getStartTime(), w.getEndTime(),
                        w.getBreakStart().orElse(null), w.getBreakEnd().orElse(null)))
                .toList();
    }

    private List<InstantRange> occupiedRanges(UUID clinicId, UUID professionalId, InstantRange period) {
        return appointments.findForProfessional(clinicId, professionalId, period.start(), period.end(),
                        AppointmentStatus.occupying())
                .stream().map(Appointment::getRange).toList();
    }

    private List<InstantRange> blockRanges(UUID clinicId, UUID professionalId, InstantRange period) {
        return blocks.findOverlapping(clinicId, List.of(professionalId), period.start(), period.end())
                .stream().map(ScheduleBlock::toRange).toList();
    }

    Instant now() {
        return clock.instant();
    }
}
