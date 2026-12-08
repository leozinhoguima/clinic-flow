package com.clinicflow.appointment;

import com.clinicflow.shared.error.BusinessRuleException;

/** Tentativa de mudar o status por um caminho que a máquina de estados não permite. */
public class InvalidStatusTransitionException extends BusinessRuleException {

    private final AppointmentStatus from;
    private final AppointmentStatus to;

    public InvalidStatusTransitionException(AppointmentStatus from, AppointmentStatus to) {
        super("Não é possível mudar um agendamento %s para %s.".formatted(from.label(), to.label()));
        this.from = from;
        this.to = to;
    }

    public AppointmentStatus getFrom() { return from; }
    public AppointmentStatus getTo() { return to; }
}
