package com.clinicflow.agenda;

import com.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.clinic.ClinicDtos.UnitResponse;
import com.clinicflow.scheduling.TimelineEntry;
import com.clinicflow.shared.web.IdName;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class AgendaDtos {

    private AgendaDtos() {
    }

    /** Agenda de uma unidade num dia LOCAL. {@code dayStart}/{@code dayEnd} = limites do dia em UTC. */
    public record AgendaDayResponse(UnitResponse unit, LocalDate date, Instant dayStart, Instant dayEnd,
                                    Instant now, Summary summary, List<AgendaProfessional> professionals) {
    }

    public record Summary(int professionals, int professionalsOnDuty, int freeSlots, int appointments) {
    }

    /**
     * Card de um profissional. {@code onDuty} = está dentro da jornada agora;
     * {@code currentAppointment} preenchido quando há alguém em atendimento.
     */
    public record AgendaProfessional(UUID id, String name, String registration, IdName specialty, IdName room,
                                     List<ShiftResponse> shifts, List<ServiceResponse> services,
                                     boolean onDuty, int freeSlots, List<AgendaSlot> slots) {
    }

    public record ShiftResponse(LocalTime start, LocalTime end, LocalTime breakStart, LocalTime breakEnd) {
    }

    /** Bloco da grade. {@code appointment} só vem quando {@code kind == APPOINTMENT}. */
    public record AgendaSlot(TimelineEntry.Kind kind, Instant startsAt, Instant endsAt, String label,
                             AppointmentResponse appointment) {
    }
}
