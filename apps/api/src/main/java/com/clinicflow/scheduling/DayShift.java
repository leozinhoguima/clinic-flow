package com.clinicflow.scheduling;

import java.time.LocalTime;
import java.util.Objects;

/**
 * Um turno de trabalho num dia, em horário LOCAL da unidade, com intervalo opcional.
 * Ex.: 08:00-18:00 com intervalo 12:00-13:00.
 */
public record DayShift(LocalTime start, LocalTime end, LocalTime breakStart, LocalTime breakEnd) {

    public DayShift {
        Objects.requireNonNull(start);
        Objects.requireNonNull(end);
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("O turno precisa terminar depois de começar");
        }
        if ((breakStart == null) != (breakEnd == null)) {
            throw new IllegalArgumentException("Intervalo precisa de início e fim");
        }
    }

    public static DayShift of(LocalTime start, LocalTime end) {
        return new DayShift(start, end, null, null);
    }

    public boolean hasBreak() {
        return breakStart != null;
    }
}
