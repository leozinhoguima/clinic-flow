package com.clinicflow.professional;

import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.shared.web.IdName;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class ProfessionalDtos {

    private ProfessionalDtos() {
    }

    public record ProfessionalResponse(UUID id, String name, String registration, IdName specialty,
                                       List<ServiceResponse> services) {
        public static ProfessionalResponse from(Professional p, List<ServiceResponse> services) {
            return new ProfessionalResponse(p.getId(), p.getName(), p.getRegistration(),
                    new IdName(p.getSpecialty().getId(), p.getSpecialty().getName()), services);
        }
    }

    /** Jornada semanal (horários locais da unidade). */
    public record WorkScheduleResponse(UUID unitId, UUID roomId, DayOfWeek dayOfWeek, LocalTime start, LocalTime end,
                                       LocalTime breakStart, LocalTime breakEnd) {
        public static WorkScheduleResponse from(WorkSchedule w) {
            return new WorkScheduleResponse(w.getUnitId(), w.getRoomId().orElse(null), w.getDayOfWeek(),
                    w.getStartTime(), w.getEndTime(), w.getBreakStart().orElse(null), w.getBreakEnd().orElse(null));
        }
    }
}
