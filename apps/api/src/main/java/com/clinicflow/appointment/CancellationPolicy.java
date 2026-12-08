package com.clinicflow.appointment;

import java.time.Duration;
import java.time.Instant;

/**
 * Política de cancelamento de uma clínica: cancelar com menos de X horas de
 * antecedência é permitido, mas fica marcado como "tardio" (para relatórios,
 * cobrança de taxa etc.). Classe pura: só recebe valores, sem banco nem Spring.
 */
public record CancellationPolicy(int minHoursInAdvance) {

    public CancellationPolicy {
        if (minHoursInAdvance < 0) {
            throw new IllegalArgumentException("A antecedência não pode ser negativa");
        }
    }

    /** true quando falta menos que o prazo mínimo para o início da consulta. */
    public boolean isLate(Instant now, Instant appointmentStart) {
        return Duration.between(now, appointmentStart).compareTo(Duration.ofHours(minHoursInAdvance)) < 0;
    }
}
