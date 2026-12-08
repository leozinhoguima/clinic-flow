package com.clinicflow.appointment;

import com.clinicflow.catalog.MedicalService;
import com.clinicflow.catalog.Specialty;
import com.clinicflow.clinic.Unit;
import com.clinicflow.shared.error.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regras da entidade: máquina de estados + regras de tempo de cada ação. */
class AppointmentTest {

    private static final UUID CLINIC = UUID.randomUUID();
    private final Instant start = Instant.parse("2026-12-10T13:00:00Z");
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        Unit unit = new Unit(UUID.randomUUID(), CLINIC, "Unidade", "São Paulo", "SP", ZoneId.of("America/Sao_Paulo"));
        MedicalService service = new MedicalService(UUID.randomUUID(), CLINIC,
                new Specialty(UUID.randomUUID(), CLINIC, "Cardiologia"), "Consulta", 45, 38000);
        appointment = Appointment.schedule(CLINIC, unit, null, null, null, service, null,
                AppointmentType.PRESENCIAL, start, null, false, null);
    }

    @Test
    void newAppointmentStartsAsAgendadoAndEndsAfterServiceDuration() {
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.AGENDADO);
        assertThat(appointment.getEndsAt()).isEqualTo(start.plus(Duration.ofMinutes(45)));
    }

    @Test
    void fullHappyPathRecordsEachChange() {
        var c1 = appointment.confirm(start.minus(Duration.ofDays(1)));
        var c2 = appointment.start(start);
        var c3 = appointment.complete();

        assertThat(c1.from()).isEqualTo(AppointmentStatus.AGENDADO);
        assertThat(c1.to()).isEqualTo(AppointmentStatus.CONFIRMADO);
        assertThat(c2.to()).isEqualTo(AppointmentStatus.EM_ATENDIMENTO);
        assertThat(c3.to()).isEqualTo(AppointmentStatus.CONCLUIDO);
    }

    @Test
    void cannotCancelACompletedAppointment() {
        appointment.start(start);
        appointment.complete();

        assertThatThrownBy(() -> appointment.cancel("motivo", start.minusSeconds(60), new CancellationPolicy(24)))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("concluído");
    }

    @Test
    void cancelRequiresAReason() {
        assertThatThrownBy(() -> appointment.cancel("  ", start.minus(Duration.ofDays(2)), new CancellationPolicy(24)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("motivo");
    }

    @Test
    void lateCancellationIsFlagged() {
        appointment.cancel("Imprevisto", start.minus(Duration.ofHours(3)), new CancellationPolicy(24));

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELADO);
        assertThat(appointment.isLateCancellation()).isTrue();
        assertThat(appointment.getCancellationReason()).isEqualTo("Imprevisto");
    }

    @Test
    void earlyCancellationIsNotLate() {
        appointment.cancel("Viagem", start.minus(Duration.ofDays(3)), new CancellationPolicy(24));

        assertThat(appointment.isLateCancellation()).isFalse();
    }

    @Test
    void cannotCancelAfterItStarted() {
        assertThatThrownBy(() -> appointment.cancel("motivo", start.plusSeconds(1), new CancellationPolicy(24)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("não compareceu");
    }

    @Test
    void noShowOnlyAfterStartTime() {
        assertThatThrownBy(() -> appointment.markNoShow(start.minusSeconds(1)))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(appointment.markNoShow(start.plus(Duration.ofMinutes(15))).to())
                .isEqualTo(AppointmentStatus.NAO_COMPARECEU);
    }

    @Test
    void startIsAllowedFromOneHourBefore() {
        assertThatThrownBy(() -> appointment.start(start.minus(Duration.ofMinutes(61))))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(appointment.start(start.minus(Duration.ofMinutes(60))).to())
                .isEqualTo(AppointmentStatus.EM_ATENDIMENTO);
    }

    @Test
    void telemedicineNeverHoldsARoom() {
        Unit unit = new Unit(UUID.randomUUID(), CLINIC, "U", "C", "SP", ZoneId.of("America/Sao_Paulo"));
        var room = new com.clinicflow.clinic.Room(UUID.randomUUID(), CLINIC, unit.getId(), "Sala 1");
        Appointment tele = Appointment.schedule(CLINIC, unit, null, room, null, appointment.getService(), null,
                AppointmentType.TELEMEDICINA, start, null, false, null);

        assertThat(tele.getRoom()).isNull();
    }
}
