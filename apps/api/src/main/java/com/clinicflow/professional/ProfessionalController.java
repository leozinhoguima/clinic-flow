package com.clinicflow.professional;

import com.clinicflow.professional.ProfessionalDtos.ProfessionalResponse;
import com.clinicflow.professional.ProfessionalDtos.WorkScheduleResponse;
import com.clinicflow.scheduling.SchedulingDtos.AvailabilityResponse;
import com.clinicflow.scheduling.SchedulingService;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/professionals")
@Tag(name = "Profissionais", description = "Profissionais, jornada e horários livres")
public class ProfessionalController {

    private final ProfessionalService professionals;
    private final SchedulingService scheduling;

    public ProfessionalController(ProfessionalService professionals, SchedulingService scheduling) {
        this.professionals = professionals;
        this.scheduling = scheduling;
    }

    @GetMapping
    @Operation(summary = "Lista os profissionais com os serviços que realizam")
    public List<ProfessionalResponse> list(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                           @RequestParam(required = false) UUID specialtyId) {
        return professionals.list(clinicId, specialtyId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe de um profissional")
    public ProfessionalResponse get(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id) {
        return professionals.get(clinicId, id);
    }

    @GetMapping("/{id}/schedule")
    @Operation(summary = "Jornada semanal (horários locais da unidade)")
    public List<WorkScheduleResponse> schedule(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id) {
        return professionals.weeklySchedule(clinicId, id);
    }

    @GetMapping("/{id}/availability")
    @Operation(summary = "Horários livres para um serviço num dia",
            description = "Calculados a partir da jornada, intervalo, bloqueios, duração do serviço e agendamentos existentes.")
    public AvailabilityResponse availability(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                             @PathVariable UUID id,
                                             @RequestParam UUID unitId,
                                             @RequestParam UUID serviceId,
                                             @Parameter(description = "Dia LOCAL da unidade (AAAA-MM-DD)")
                                             @RequestParam LocalDate date) {
        return scheduling.availability(clinicId, id, unitId, serviceId, date);
    }
}
