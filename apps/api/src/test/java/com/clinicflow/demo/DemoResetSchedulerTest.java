package com.clinicflow.demo;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class DemoResetSchedulerTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Test
    void emptyDatabaseNeedsSeeding() {
        assertThat(DemoResetScheduler.isStale(null, Instant.parse("2026-12-08T12:00:00Z"), SAO_PAULO)).isTrue();
    }

    @Test
    void dataFromTodayIsKept() {
        assertThat(DemoResetScheduler.isStale(Instant.parse("2026-12-08T04:00:00Z"),
                Instant.parse("2026-12-08T23:00:00Z"), SAO_PAULO)).isFalse();
    }

    @Test
    void theDayIsCountedInTheConfiguredZoneNotInUtc() {
        // Semeado às 22:00 de São Paulo do dia 7 (01:00 UTC do dia 8); às 10:00 do dia 8 já é "ontem".
        assertThat(DemoResetScheduler.isStale(Instant.parse("2026-12-08T01:00:00Z"),
                Instant.parse("2026-12-08T13:00:00Z"), SAO_PAULO)).isTrue();
        // Mas ainda no dia 7 em São Paulo (23:30), não é desatualizado.
        assertThat(DemoResetScheduler.isStale(Instant.parse("2026-12-08T01:00:00Z"),
                Instant.parse("2026-12-08T02:30:00Z"), SAO_PAULO)).isFalse();
    }
}
