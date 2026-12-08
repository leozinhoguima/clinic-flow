package com.clinicflow.shared.time;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Intervalo semiaberto [start, end), o mesmo usado pelo tstzrange '[)' no banco:
 * 09:00-09:30 e 09:30-10:00 encostam, mas não se sobrepõem.
 */
public record InstantRange(Instant start, Instant end) {

    public InstantRange {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("O início precisa ser antes do fim");
        }
    }

    public static InstantRange of(Instant start, Duration duration) {
        return new InstantRange(start, start.plus(duration));
    }

    public boolean overlaps(InstantRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean contains(InstantRange other) {
        return !other.start.isBefore(start) && !other.end.isAfter(end);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
