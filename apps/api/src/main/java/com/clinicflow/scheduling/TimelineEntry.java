package com.clinicflow.scheduling;

import com.clinicflow.shared.time.InstantRange;

import java.util.UUID;

/**
 * Um bloco da grade do dia de um profissional.
 *
 * @param appointmentId preenchido só quando {@code kind == APPOINTMENT}
 * @param label         motivo do bloqueio, quando houver
 */
public record TimelineEntry(Kind kind, InstantRange range, UUID appointmentId, String label) {

    public enum Kind {
        /** Horário livre, ainda no futuro. */
        FREE,
        /** Horário livre que já passou (não dá mais para agendar). */
        PAST,
        /** Intervalo da jornada (almoço, pausa). */
        BREAK,
        /** Bloqueio pontual: férias, folga, congresso. */
        BLOCKED,
        /** Ocupado por um agendamento. */
        APPOINTMENT
    }
}
