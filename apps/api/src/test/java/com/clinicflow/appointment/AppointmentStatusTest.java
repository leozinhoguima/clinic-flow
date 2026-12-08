package com.clinicflow.appointment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static com.clinicflow.appointment.AppointmentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class AppointmentStatusTest {

    @ParameterizedTest(name = "{0} -> {1} é permitido")
    @CsvSource({
            "AGENDADO, CONFIRMADO", "AGENDADO, EM_ATENDIMENTO", "AGENDADO, CANCELADO",
            "AGENDADO, NAO_COMPARECEU", "AGENDADO, REAGENDADO",
            "CONFIRMADO, EM_ATENDIMENTO", "CONFIRMADO, CANCELADO", "CONFIRMADO, NAO_COMPARECEU",
            "CONFIRMADO, REAGENDADO", "EM_ATENDIMENTO, CONCLUIDO"
    })
    void allowsValidTransitions(AppointmentStatus from, AppointmentStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} é bloqueado")
    @CsvSource({
            "CONCLUIDO, CANCELADO", "CONCLUIDO, AGENDADO", "CANCELADO, CONFIRMADO",
            "EM_ATENDIMENTO, CANCELADO", "CONFIRMADO, AGENDADO", "AGENDADO, CONCLUIDO",
            "REAGENDADO, CONFIRMADO", "NAO_COMPARECEU, EM_ATENDIMENTO"
    })
    void blocksInvalidTransitions(AppointmentStatus from, AppointmentStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(names = {"CONCLUIDO", "CANCELADO", "NAO_COMPARECEU", "REAGENDADO"})
    void finalStatusesHaveNoWayOut(AppointmentStatus status) {
        assertThat(status.isFinal()).isTrue();
        assertThat(status.allowedTransitions()).isEmpty();
    }

    @Test
    void occupyingStatusesMatchTheDatabaseConstraint() {
        // Precisa bater com o WHERE das constraints de exclusão da migration V3.
        assertThat(AppointmentStatus.occupying()).containsExactlyInAnyOrder(AGENDADO, CONFIRMADO, EM_ATENDIMENTO, CONCLUIDO);
    }
}
