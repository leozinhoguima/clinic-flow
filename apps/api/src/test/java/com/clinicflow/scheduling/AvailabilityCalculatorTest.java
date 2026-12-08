package com.clinicflow.scheduling;

import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AvailabilityCalculatorTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final ZoneId MANAUS = ZoneId.of("America/Manaus");
    private static final LocalDate DAY = LocalDate.of(2026, 12, 10); // quinta-feira
    private static final Instant LONG_AGO = Instant.parse("2020-01-01T00:00:00Z");

    private static final DayShift SHIFT = new DayShift(LocalTime.of(8, 0), LocalTime.of(12, 0),
            LocalTime.of(10, 0), LocalTime.of(10, 30));

    private static Instant at(int hour, int minute) {
        return TimeZones.toInstant(DAY, LocalTime.of(hour, minute), SAO_PAULO);
    }

    @Nested
    class FreeSlots {

        @Test
        void splitsTheShiftAroundTheBreak() {
            List<InstantRange> windows = AvailabilityCalculator.workingWindows(DAY, SAO_PAULO, List.of(SHIFT));

            assertThat(windows).containsExactly(new InstantRange(at(8, 0), at(10, 0)), new InstantRange(at(10, 30), at(12, 0)));
        }

        @Test
        void serviceMustFitEntirelyInsideAWindow() {
            List<InstantRange> slots = AvailabilityCalculator.freeSlots(DAY, SAO_PAULO, List.of(SHIFT), List.of(),
                    Duration.ofMinutes(45), Duration.ofMinutes(15), LONG_AGO);

            // 08:00..09:15 antes do intervalo; 10:30..11:15 depois. 09:30 não cabe (acabaria 10:15).
            assertThat(slots).extracting(InstantRange::start)
                    .contains(at(8, 0), at(9, 15), at(10, 30), at(11, 15))
                    .doesNotContain(at(9, 30), at(10, 0), at(11, 30));
        }

        @Test
        void alsoOffersTheMomentAnAppointmentEndsEvenOffTheStep() {
            // Consulta 08:00–08:20: o horário 08:20 está fora do passo de 15 min, mas precisa ser oferecido.
            List<InstantRange> busy = List.of(new InstantRange(at(8, 0), at(8, 20)));
            List<InstantRange> slots = AvailabilityCalculator.freeSlots(DAY, SAO_PAULO, List.of(SHIFT), busy,
                    Duration.ofMinutes(30), Duration.ofMinutes(15), LONG_AGO);

            assertThat(slots).extracting(InstantRange::start)
                    .startsWith(at(8, 20), at(8, 30))
                    .doesNotContain(at(8, 0), at(8, 15));
        }

        @Test
        void offersTheLatestStartThatStillFitsBeforeTheNextAppointment() {
            // Livre 08:00–08:50 (consulta às 08:50): um serviço de 20 min pode começar às 08:30 (fim colado).
            List<InstantRange> busy = List.of(new InstantRange(at(8, 50), at(9, 30)));
            List<InstantRange> slots = AvailabilityCalculator.freeSlots(DAY, SAO_PAULO, List.of(SHIFT), busy,
                    Duration.ofMinutes(20), Duration.ofMinutes(60), LONG_AGO);

            assertThat(slots).extracting(InstantRange::start).contains(at(8, 0), at(8, 30), at(9, 30), at(9, 40));
        }

        @Test
        void skipsBusyTimesAndThePast() {
            List<InstantRange> busy = List.of(new InstantRange(at(8, 30), at(9, 0)));
            List<InstantRange> slots = AvailabilityCalculator.freeSlots(DAY, SAO_PAULO, List.of(SHIFT), busy,
                    Duration.ofMinutes(30), Duration.ofMinutes(30), at(9, 10));

            // 08:00 e 08:30 já passaram/ocupado; 09:00 começou antes de "agora" (09:10).
            assertThat(slots).extracting(InstantRange::start).containsExactly(at(9, 30), at(10, 30), at(11, 0), at(11, 30));
        }

        @Test
        void adjacentAppointmentsDoNotBlock() {
            List<InstantRange> busy = List.of(new InstantRange(at(8, 0), at(8, 30)));
            List<InstantRange> slots = AvailabilityCalculator.freeSlots(DAY, SAO_PAULO, List.of(SHIFT), busy,
                    Duration.ofMinutes(30), Duration.ofMinutes(30), LONG_AGO);

            assertThat(slots).extracting(InstantRange::start).contains(at(8, 30));
        }
    }

    @Nested
    class CheckBookable {

        @Test
        void acceptsTimeInsideTheShift() {
            assertThat(AvailabilityCalculator.checkBookable(new InstantRange(at(8, 0), at(8, 45)), SAO_PAULO,
                    List.of(SHIFT), List.of(), LONG_AGO)).isEmpty();
        }

        @Test
        void rejectsThePast() {
            assertThat(AvailabilityCalculator.checkBookable(new InstantRange(at(8, 0), at(8, 45)), SAO_PAULO,
                    List.of(SHIFT), List.of(), at(8, 1))).contains(BookingProblem.IN_THE_PAST);
        }

        @Test
        void rejectsOutsideWorkingHours() {
            assertThat(AvailabilityCalculator.checkBookable(new InstantRange(at(11, 30), at(12, 15)), SAO_PAULO,
                    List.of(SHIFT), List.of(), LONG_AGO)).contains(BookingProblem.OUTSIDE_WORKING_HOURS);
        }

        @Test
        void rejectsDuringTheBreak() {
            assertThat(AvailabilityCalculator.checkBookable(new InstantRange(at(9, 45), at(10, 15)), SAO_PAULO,
                    List.of(SHIFT), List.of(), LONG_AGO)).contains(BookingProblem.DURING_BREAK);
        }

        @Test
        void rejectsBlockedTimes() {
            List<InstantRange> vacation = List.of(new InstantRange(at(0, 0), at(23, 59)));
            assertThat(AvailabilityCalculator.checkBookable(new InstantRange(at(8, 0), at(8, 30)), SAO_PAULO,
                    List.of(SHIFT), vacation, LONG_AGO)).contains(BookingProblem.BLOCKED);
        }

        @Test
        void lateNightInManausBelongsToTheLocalDayEvenIfItIsTomorrowInUtc() {
            DayShift night = new DayShift(LocalTime.of(16, 0), LocalTime.of(23, 59), null, null);
            Instant start = TimeZones.toInstant(DAY, LocalTime.of(23, 30), MANAUS);

            assertThat(start).isEqualTo(Instant.parse("2026-12-11T03:30:00Z")); // já é dia 11 em UTC
            assertThat(AvailabilityCalculator.checkBookable(InstantRange.of(start, Duration.ofMinutes(20)), MANAUS,
                    List.of(night), List.of(), LONG_AGO)).isEmpty();
        }
    }

    @Nested
    class DayTimeline {

        @Test
        void fillsGapsAroundAppointmentsBreaksAndBlocks() {
            UUID appointmentId = UUID.randomUUID();
            var entries = AvailabilityCalculator.dayTimeline(DAY, SAO_PAULO, List.of(SHIFT),
                    Map.of(appointmentId, new InstantRange(at(8, 15), at(9, 0))),
                    Map.of(new InstantRange(at(11, 0), at(12, 0)), "Reunião"),
                    Duration.ofMinutes(30), Duration.ofMinutes(10), LONG_AGO);

            assertThat(entries).extracting(e -> e.kind() + "@" + TimeZones.toLocal(e.range().start(), SAO_PAULO).toLocalTime())
                    .containsExactly(
                            "FREE@08:00",        // 15 min antes da consulta
                            "APPOINTMENT@08:15",
                            "FREE@09:00", "FREE@09:30",
                            "BREAK@10:00",
                            "FREE@10:30",
                            "BLOCKED@11:00");
        }

        @Test
        void leftoversShorterThanTheShortestServiceAreHidden() {
            // Consulta 08:00–08:50 deixa uma sobra de 10 min até 09:00: com serviço mínimo de 20 min, não aparece.
            var entries = AvailabilityCalculator.dayTimeline(DAY, SAO_PAULO, List.of(DayShift.of(LocalTime.of(8, 0), LocalTime.of(9, 30))),
                    Map.of(UUID.randomUUID(), new InstantRange(at(8, 0), at(8, 50))), Map.of(),
                    Duration.ofMinutes(30), Duration.ofMinutes(20), LONG_AGO);

            assertThat(entries).extracting(e -> e.kind() + "@" + TimeZones.toLocal(e.range().start(), SAO_PAULO).toLocalTime())
                    .containsExactly("APPOINTMENT@08:00", "FREE@08:50");
        }

        @Test
        void freeTimeBeforeNowIsMarkedAsPast() {
            var entries = AvailabilityCalculator.dayTimeline(DAY, SAO_PAULO, List.of(DayShift.of(LocalTime.of(8, 0), LocalTime.of(9, 0))),
                    Map.of(), Map.of(), Duration.ofMinutes(30), Duration.ofMinutes(10), at(8, 40));

            assertThat(entries).extracting(TimelineEntry::kind)
                    .containsExactly(TimelineEntry.Kind.PAST, TimelineEntry.Kind.PAST);
        }
    }
}
