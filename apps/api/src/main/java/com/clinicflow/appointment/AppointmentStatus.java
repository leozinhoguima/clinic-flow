package com.clinicflow.appointment;

/**
 * Status de um agendamento. As transições permitidas (máquina de estados)
 * são definidas na Fase 2.
 */
public enum AppointmentStatus {
    AGENDADO,
    CONFIRMADO,
    EM_ATENDIMENTO,
    CONCLUIDO,
    CANCELADO,
    NAO_COMPARECEU,
    REAGENDADO
}
