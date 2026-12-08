package com.clinicflow.shared;

import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class TimeZonesTest {

    @Test
    void sameWallClockTimeIsADifferentInstantInEachUnit() {
        LocalDate day = LocalDate.of(2026, 12, 8);
        Instant sp = TimeZones.toInstant(day, LocalTime.of(9, 0), ZoneId.of("America/Sao_Paulo"));
        Instant manaus = TimeZones.toInstant(day, LocalTime.of(9, 0), ZoneId.of("America/Manaus"));

        assertThat(sp).isEqualTo(Instant.parse("2026-12-08T12:00:00Z"));
        assertThat(manaus).isEqualTo(Instant.parse("2026-12-08T13:00:00Z"));
    }

    @Test
    void dayRangeIsInUtcAndHalfOpen() {
        InstantRange day = TimeZones.dayRange(LocalDate.of(2026, 12, 8), ZoneId.of("America/Manaus"));

        assertThat(day.start()).isEqualTo(Instant.parse("2026-12-08T04:00:00Z"));
        assertThat(day.end()).isEqualTo(Instant.parse("2026-12-09T04:00:00Z"));
    }

    @Test
    void localDateDependsOnTheUnitZone() {
        Instant instant = Instant.parse("2026-12-09T03:30:00Z");

        assertThat(TimeZones.toLocalDate(instant, ZoneId.of("America/Manaus"))).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(TimeZones.toLocalDate(instant, ZoneId.of("America/Sao_Paulo"))).isEqualTo(LocalDate.of(2026, 12, 9));
    }

    @Test
    void validatesZoneIds() {
        assertThat(TimeZones.isValidZone("America/Belem")).isTrue();
        assertThat(TimeZones.isValidZone("Brasil/Manaus")).isFalse();
    }
}
