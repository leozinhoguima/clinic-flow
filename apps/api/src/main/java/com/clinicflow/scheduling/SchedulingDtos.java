package com.clinicflow.scheduling;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class SchedulingDtos {

    private SchedulingDtos() {
    }

    public record SlotResponse(Instant startsAt, Instant endsAt) {
    }

    /** Horários livres para um serviço. Instantes em UTC; "timezone" diz como exibir. */
    public record AvailabilityResponse(UUID professionalId, UUID unitId, UUID serviceId, LocalDate date,
                                       String timezone, int durationMinutes, List<SlotResponse> slots) {
    }
}
