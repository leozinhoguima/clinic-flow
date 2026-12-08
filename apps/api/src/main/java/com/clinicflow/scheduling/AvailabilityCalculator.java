package com.clinicflow.scheduling;

import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Cálculo de disponibilidade, 100% puro: recebe a jornada, os bloqueios, os
 * agendamentos e o "agora" como parâmetros e devolve resultados. Não acessa banco
 * nem relógio, por isso os testes são simples e determinísticos.
 *
 * <p>Ideia central: a jornada do dia (em horário local) vira "janelas" em UTC;
 * o intervalo divide a janela em duas; bloqueios e agendamentos são buracos.
 */
public final class AvailabilityCalculator {

    /** Sobra mínima padrão quando o profissional não tem serviço cadastrado. */
    public static final Duration DEFAULT_MIN_FREE_BLOCK = Duration.ofMinutes(10);

    private AvailabilityCalculator() {
    }

    /** Janelas de trabalho do dia (turnos menos intervalos), já convertidas para UTC. */
    public static List<InstantRange> workingWindows(LocalDate date, ZoneId zone, List<DayShift> shifts) {
        List<InstantRange> windows = new ArrayList<>();
        for (DayShift shift : shifts) {
            Instant start = TimeZones.toInstant(date, shift.start(), zone);
            Instant end = TimeZones.toInstant(date, shift.end(), zone);
            if (shift.hasBreak()) {
                Instant breakStart = TimeZones.toInstant(date, shift.breakStart(), zone);
                Instant breakEnd = TimeZones.toInstant(date, shift.breakEnd(), zone);
                addIfNotEmpty(windows, start, breakStart);
                addIfNotEmpty(windows, breakEnd, end);
            } else {
                windows.add(new InstantRange(start, end));
            }
        }
        windows.sort(Comparator.comparing(InstantRange::start));
        return windows;
    }

    /**
     * Horários em que um serviço de {@code duration} cabe inteiro. Os inícios
     * testados são:
     * <ul>
     *   <li>a cada {@code step} a partir do começo de cada janela;</li>
     *   <li>o fim de cada ocupação (consulta ou bloqueio): logo depois de uma
     *       consulta de 20 min às 16:20, "16:40" precisa ser oferecido, mesmo fora
     *       do passo de 15 min;</li>
     *   <li>o último início que ainda cabe antes de cada ocupação e antes do fim da
     *       janela (encaixe colado na próxima consulta).</li>
     * </ul>
     * Assim, todo espaço livre em que o serviço cabe tem pelo menos uma opção.
     *
     * @param busy agendamentos que ocupam horário + bloqueios (tudo junto)
     */
    public static List<InstantRange> freeSlots(LocalDate date, ZoneId zone, List<DayShift> shifts,
                                               List<InstantRange> busy, Duration duration, Duration step, Instant now) {
        List<InstantRange> slots = new ArrayList<>();
        for (InstantRange window : workingWindows(date, zone, shifts)) {
            TreeSet<Instant> starts = new TreeSet<>();
            for (Instant start = window.start(); start.isBefore(window.end()); start = start.plus(step)) {
                starts.add(start);
            }
            starts.add(window.end().minus(duration));
            for (InstantRange b : busy) {
                starts.add(b.end());
                starts.add(b.start().minus(duration));
            }
            for (Instant start : starts) {
                InstantRange candidate = InstantRange.of(start, duration);
                if (window.contains(candidate) && !start.isBefore(now) && busy.stream().noneMatch(candidate::overlaps)) {
                    slots.add(candidate);
                }
            }
        }
        return slots;
    }

    /**
     * Verifica se um horário pode ser agendado quanto à jornada, intervalo,
     * bloqueios e passado. Conflito com outros agendamentos é checado à parte,
     * porque vira HTTP 409 e não 422.
     *
     * @param shifts turnos do dia LOCAL em que o horário começa
     */
    public static Optional<BookingProblem> checkBookable(InstantRange requested, ZoneId zone, List<DayShift> shifts,
                                                         List<InstantRange> blocks, Instant now) {
        if (requested.start().isBefore(now)) {
            return Optional.of(BookingProblem.IN_THE_PAST);
        }
        LocalDate localDate = TimeZones.toLocalDate(requested.start(), zone);
        boolean insideAWindow = workingWindows(localDate, zone, shifts).stream().anyMatch(w -> w.contains(requested));
        if (!insideAWindow) {
            boolean insideAShift = shifts.stream()
                    .map(s -> new InstantRange(TimeZones.toInstant(localDate, s.start(), zone),
                            TimeZones.toInstant(localDate, s.end(), zone)))
                    .anyMatch(r -> r.contains(requested));
            return Optional.of(insideAShift ? BookingProblem.DURING_BREAK : BookingProblem.OUTSIDE_WORKING_HOURS);
        }
        if (blocks.stream().anyMatch(requested::overlaps)) {
            return Optional.of(BookingProblem.BLOCKED);
        }
        return Optional.empty();
    }

    /**
     * Monta a grade do dia de um profissional: agendamentos, intervalos, bloqueios
     * e os espaços livres entre eles (em blocos de até {@code gridStep}).
     *
     * @param appointments agendamentos a exibir (id → horário)
     * @param blocks       bloqueios (horário → motivo)
     * @param minFree      blocos livres menores que isso não aparecem (ex.: o serviço
     *                     mais curto do profissional: uma sobra de 10 min não cabe nada)
     */
    public static List<TimelineEntry> dayTimeline(LocalDate date, ZoneId zone, List<DayShift> shifts,
                                                  Map<UUID, InstantRange> appointments,
                                                  Map<InstantRange, String> blocks,
                                                  Duration gridStep, Duration minFree, Instant now) {
        List<TimelineEntry> entries = new ArrayList<>();
        appointments.forEach((id, range) -> entries.add(new TimelineEntry(TimelineEntry.Kind.APPOINTMENT, range, id, null)));

        for (DayShift shift : shifts) {
            if (shift.hasBreak()) {
                entries.add(new TimelineEntry(TimelineEntry.Kind.BREAK, new InstantRange(
                        TimeZones.toInstant(date, shift.breakStart(), zone),
                        TimeZones.toInstant(date, shift.breakEnd(), zone)), null, "Intervalo"));
            }
        }

        List<InstantRange> windows = workingWindows(date, zone, shifts);
        // Bloqueios recortados para dentro das janelas (um bloqueio de férias cobre dias inteiros).
        blocks.forEach((range, reason) -> {
            for (InstantRange w : windows) {
                if (w.overlaps(range)) {
                    Instant s = max(w.start(), range.start());
                    Instant e = min(w.end(), range.end());
                    entries.add(new TimelineEntry(TimelineEntry.Kind.BLOCKED, new InstantRange(s, e), null, reason));
                }
            }
        });

        List<InstantRange> busy = new ArrayList<>(appointments.values());
        busy.addAll(blocks.keySet());
        busy.sort(Comparator.comparing(InstantRange::start));

        // Percorre cada janela com um "cursor": pula o que está ocupado e preenche o resto com livres.
        for (InstantRange window : windows) {
            Instant cursor = window.start();
            while (cursor.isBefore(window.end())) {
                final Instant at = cursor;
                Optional<InstantRange> covering = busy.stream()
                        .filter(b -> !b.start().isAfter(at) && b.end().isAfter(at))
                        .max(Comparator.comparing(InstantRange::end));
                if (covering.isPresent()) {
                    cursor = covering.get().end();
                    continue;
                }
                Instant nextBusyStart = busy.stream().map(InstantRange::start)
                        .filter(s -> s.isAfter(at)).min(Comparator.naturalOrder()).orElse(window.end());
                Instant end = min(min(nextBusyStart, window.end()), at.plus(gridStep));
                InstantRange free = new InstantRange(at, end);
                if (free.duration().compareTo(minFree) >= 0) {
                    TimelineEntry.Kind kind = at.isBefore(now) ? TimelineEntry.Kind.PAST : TimelineEntry.Kind.FREE;
                    entries.add(new TimelineEntry(kind, free, null, null));
                }
                cursor = end;
            }
        }

        entries.sort(Comparator.comparing((TimelineEntry e) -> e.range().start()).thenComparing(e -> e.kind().ordinal()));
        return entries;
    }

    private static void addIfNotEmpty(List<InstantRange> list, Instant start, Instant end) {
        if (start.isBefore(end)) {
            list.add(new InstantRange(start, end));
        }
    }

    private static Instant max(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }

    private static Instant min(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }
}
