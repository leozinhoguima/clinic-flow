package com.clinicflow.appointment;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CancellationPolicyTest {

    private final Instant start = Instant.parse("2026-12-10T13:00:00Z");
    private final CancellationPolicy policy = new CancellationPolicy(24);

    @Test
    void cancellingWithMoreThanTheDeadlineIsNotLate() {
        assertThat(policy.isLate(start.minus(Duration.ofHours(30)), start)).isFalse();
    }

    @Test
    void cancellingExactlyAtTheDeadlineIsNotLate() {
        assertThat(policy.isLate(start.minus(Duration.ofHours(24)), start)).isFalse();
    }

    @Test
    void cancellingInsideTheDeadlineIsLate() {
        assertThat(policy.isLate(start.minus(Duration.ofHours(23).plusMinutes(59)), start)).isTrue();
    }

    @Test
    void zeroHoursMeansNeverLateBeforeStart() {
        assertThat(new CancellationPolicy(0).isLate(start.minusSeconds(1), start)).isFalse();
    }

    @Test
    void rejectsNegativeDeadline() {
        assertThatThrownBy(() -> new CancellationPolicy(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
