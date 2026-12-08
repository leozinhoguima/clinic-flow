package com.clinicflow.appointment;

import com.clinicflow.appointment.AppointmentDtos.CancelRequest;
import com.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.clinicflow.catalog.CatalogService;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.catalog.Specialty;
import com.clinicflow.clinic.Clinic;
import com.clinicflow.clinic.ClinicService;
import com.clinicflow.clinic.RoomRepository;
import com.clinicflow.clinic.Unit;
import com.clinicflow.patient.Patient;
import com.clinicflow.patient.PatientService;
import com.clinicflow.professional.Professional;
import com.clinicflow.professional.ProfessionalService;
import com.clinicflow.scheduling.SchedulingService;
import com.clinicflow.shared.config.ClinicflowProperties;
import com.clinicflow.shared.error.BusinessRuleException;
import com.clinicflow.shared.error.ConflictException;
import com.clinicflow.shared.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Teste de unidade do caso de uso, com os colaboradores "falsos" (mocks do
 * Mockito), sem Spring nem banco. É o equivalente a usar jest.fn() nos providers
 * de um TestingModule do Nest. O relógio é fixo, então "agora" é previsível.
 */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final UUID CLINIC = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");
    private static final Instant START = Instant.parse("2026-12-09T13:00:00Z");

    @Mock AppointmentRepository appointments;
    @Mock AppointmentStatusHistoryRepository history;
    @Mock RoomRepository rooms;
    @Mock ClinicService clinics;
    @Mock ProfessionalService professionals;
    @Mock PatientService patients;
    @Mock CatalogService catalog;
    @Mock SchedulingService scheduling;

    private AppointmentService service;
    private Unit unit;
    private Professional professional;
    private Patient patient;
    private MedicalService medicalService;

    @BeforeEach
    void setUp() {
        var properties = new ClinicflowProperties(new ClinicflowProperties.Cors(List.of()),
                new ClinicflowProperties.Demo("Dra. Helena Silveira", "Diretoria Clínica", false, "", "UTC"));
        service = new AppointmentService(appointments, history, rooms, clinics, professionals, patients, catalog,
                scheduling, properties, Clock.fixed(NOW, ZoneOffset.UTC));

        unit = new Unit(UUID.randomUUID(), CLINIC, "Unidade Jardins", "São Paulo", "SP", ZoneId.of("America/Sao_Paulo"));
        Specialty cardio = new Specialty(UUID.randomUUID(), CLINIC, "Cardiologia");
        professional = new Professional(UUID.randomUUID(), CLINIC, cardio, "Dr. Teste", "CRM", "1", "SP");
        patient = new Patient(CLINIC, "Paciente", "12345678909", LocalDate.of(1990, 1, 1), null, null, null, null);
        medicalService = new MedicalService(UUID.randomUUID(), CLINIC, cardio, "Consulta", 45, 38000);
    }

    private CreateAppointmentRequest request() {
        return new CreateAppointmentRequest(unit.getId(), professional.getId(), patient.getId(), medicalService.getId(),
                AppointmentType.PRESENCIAL, START, null, null, false);
    }

    private void entitiesExist() {
        when(clinics.requireUnit(CLINIC, unit.getId())).thenReturn(unit);
        when(professionals.requireProfessional(CLINIC, professional.getId())).thenReturn(professional);
        when(patients.requirePatient(CLINIC, patient.getId())).thenReturn(patient);
        when(catalog.requireService(CLINIC, medicalService.getId())).thenReturn(medicalService);
    }

    @Test
    void createsAppointmentAndRecordsHistoryWithTheDemoUser() {
        entitiesExist();
        when(professionals.offersService(CLINIC, professional.getId(), medicalService.getId())).thenReturn(true);
        when(scheduling.validateWithinSchedule(eq(CLINIC), eq(unit), eq(professional.getId()), any())).thenReturn(Optional.empty());

        var response = service.create(CLINIC, request());

        assertThat(response.status()).isEqualTo(AppointmentStatus.AGENDADO);
        assertThat(response.endsAt()).isEqualTo(START.plus(Duration.ofMinutes(45)));
        assertThat(response.patient().cpfMasked()).isEqualTo("***.456.789-**");

        ArgumentCaptor<AppointmentStatusHistory> captor = ArgumentCaptor.forClass(AppointmentStatusHistory.class);
        verify(history).save(captor.capture());
        assertThat(captor.getValue().getFromStatus()).isNull();
        assertThat(captor.getValue().getToStatus()).isEqualTo(AppointmentStatus.AGENDADO);
        assertThat(captor.getValue().getChangedBy()).isEqualTo("Dra. Helena Silveira · Diretoria Clínica");
    }

    @Test
    void refusesWithConflictWhenTheProfessionalIsBusy() {
        entitiesExist();
        when(professionals.offersService(CLINIC, professional.getId(), medicalService.getId())).thenReturn(true);
        when(scheduling.validateWithinSchedule(eq(CLINIC), eq(unit), eq(professional.getId()), any())).thenReturn(Optional.empty());
        when(appointments.professionalHasOverlap(eq(CLINIC), eq(professional.getId()), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(CLINIC, request()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("profissional");
        verify(appointments, never()).saveAndFlush(any());
    }

    @Test
    void refusesWhenTheProfessionalDoesNotOfferTheService() {
        entitiesExist();
        when(professionals.offersService(CLINIC, professional.getId(), medicalService.getId())).thenReturn(false);

        assertThatThrownBy(() -> service.create(CLINIC, request()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("não realiza");
        verify(appointments, never()).saveAndFlush(any());
    }

    @Test
    void appointmentFromAnotherClinicIsNotFound() {
        UUID otherClinic = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(appointments.findByIdAndClinicId(appointmentId, otherClinic)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(otherClinic, appointmentId, new CancelRequest("motivo")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancellingWithinTheClinicDeadlineIsMarkedLate() {
        Appointment appointment = Appointment.schedule(CLINIC, unit, professional, null, patient, medicalService, null,
                AppointmentType.PRESENCIAL, NOW.plus(Duration.ofHours(5)), null, false, null);
        when(appointments.findByIdAndClinicId(appointment.getId(), CLINIC)).thenReturn(Optional.of(appointment));
        when(clinics.requireClinic(CLINIC)).thenReturn(new Clinic(CLINIC, "Clínica", "c", 24));

        var response = service.cancel(CLINIC, appointment.getId(), new CancelRequest("Imprevisto"));

        assertThat(response.status()).isEqualTo(AppointmentStatus.CANCELADO);
        assertThat(response.lateCancellation()).isTrue();
        assertThat(response.cancellationReason()).isEqualTo("Imprevisto");
    }
}
