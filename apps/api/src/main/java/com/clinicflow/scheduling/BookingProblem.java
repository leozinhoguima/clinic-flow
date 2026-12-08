package com.clinicflow.scheduling;

/** Motivos pelos quais um horário não pode ser agendado (independentes de conflito). */
public enum BookingProblem {
    IN_THE_PAST("Não é possível agendar no passado."),
    OUTSIDE_WORKING_HOURS("O horário está fora da jornada do profissional nesta unidade."),
    DURING_BREAK("O horário coincide com o intervalo do profissional."),
    BLOCKED("O profissional está com a agenda bloqueada nesse horário (férias, folga ou ausência).");

    private final String message;

    BookingProblem(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
