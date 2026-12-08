package com.clinicflow.appointment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Status de um agendamento como máquina de estados.
 *
 * <pre>
 *   AGENDADO ──► CONFIRMADO ──► EM_ATENDIMENTO ──► CONCLUIDO
 *      │  │          │  │
 *      │  └──────────┼──┴──► CANCELADO | NAO_COMPARECEU | REAGENDADO
 *      └─────────────┴─────► EM_ATENDIMENTO (paciente chegou sem confirmar)
 * </pre>
 *
 * CONCLUIDO, CANCELADO, NAO_COMPARECEU e REAGENDADO são finais: nada sai deles.
 * A tabela de transições vive aqui, num só lugar, e é testada sem Spring nem banco.
 */
public enum AppointmentStatus {
    AGENDADO,
    CONFIRMADO,
    EM_ATENDIMENTO,
    CONCLUIDO,
    CANCELADO,
    NAO_COMPARECEU,
    REAGENDADO;

    private static final Map<AppointmentStatus, Set<AppointmentStatus>> TRANSITIONS = new EnumMap<>(AppointmentStatus.class);

    static {
        TRANSITIONS.put(AGENDADO, EnumSet.of(CONFIRMADO, EM_ATENDIMENTO, CANCELADO, NAO_COMPARECEU, REAGENDADO));
        TRANSITIONS.put(CONFIRMADO, EnumSet.of(EM_ATENDIMENTO, CANCELADO, NAO_COMPARECEU, REAGENDADO));
        TRANSITIONS.put(EM_ATENDIMENTO, EnumSet.of(CONCLUIDO));
        TRANSITIONS.put(CONCLUIDO, EnumSet.noneOf(AppointmentStatus.class));
        TRANSITIONS.put(CANCELADO, EnumSet.noneOf(AppointmentStatus.class));
        TRANSITIONS.put(NAO_COMPARECEU, EnumSet.noneOf(AppointmentStatus.class));
        TRANSITIONS.put(REAGENDADO, EnumSet.noneOf(AppointmentStatus.class));
    }

    /** Status que ocupam o horário. Precisa bater com o WHERE das constraints de exclusão (V3). */
    private static final Set<AppointmentStatus> OCCUPYING = EnumSet.of(AGENDADO, CONFIRMADO, EM_ATENDIMENTO, CONCLUIDO);

    public boolean canTransitionTo(AppointmentStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<AppointmentStatus> allowedTransitions() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isFinal() {
        return TRANSITIONS.get(this).isEmpty();
    }

    public boolean occupiesSlot() {
        return OCCUPYING.contains(this);
    }

    public static Set<AppointmentStatus> occupying() {
        return Collections.unmodifiableSet(OCCUPYING);
    }

    /** Rótulo em português para mensagens de erro. */
    public String label() {
        return switch (this) {
            case AGENDADO -> "agendado";
            case CONFIRMADO -> "confirmado";
            case EM_ATENDIMENTO -> "em atendimento";
            case CONCLUIDO -> "concluído";
            case CANCELADO -> "cancelado";
            case NAO_COMPARECEU -> "não compareceu";
            case REAGENDADO -> "reagendado";
        };
    }
}
