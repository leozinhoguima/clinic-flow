package com.clinicflow.professional;

import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.professional.ProfessionalDtos.ProfessionalResponse;
import com.clinicflow.professional.ProfessionalDtos.WorkScheduleResponse;
import com.clinicflow.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Consultas sobre profissionais (o cadastro é só leitura nesta demo). */
@Service
@Transactional(readOnly = true)
public class ProfessionalService {

    private final ProfessionalRepository professionals;
    private final ProfessionalServiceLinkRepository links;
    private final WorkScheduleRepository schedules;

    public ProfessionalService(ProfessionalRepository professionals, ProfessionalServiceLinkRepository links,
                               WorkScheduleRepository schedules) {
        this.professionals = professionals;
        this.links = links;
        this.schedules = schedules;
    }

    public List<ProfessionalResponse> list(UUID clinicId, UUID specialtyId) {
        List<Professional> list = professionals.findByClinicIdAndActiveTrueOrderByNameAsc(clinicId).stream()
                .filter(p -> specialtyId == null || p.getSpecialty().getId().equals(specialtyId))
                .toList();
        Map<UUID, List<ServiceResponse>> services = servicesByProfessional(clinicId, list.stream().map(Professional::getId).toList());
        return list.stream().map(p -> ProfessionalResponse.from(p, services.getOrDefault(p.getId(), List.of()))).toList();
    }

    public ProfessionalResponse get(UUID clinicId, UUID professionalId) {
        Professional p = requireProfessional(clinicId, professionalId);
        return ProfessionalResponse.from(p, servicesByProfessional(clinicId, List.of(p.getId())).getOrDefault(p.getId(), List.of()));
    }

    public List<WorkScheduleResponse> weeklySchedule(UUID clinicId, UUID professionalId) {
        requireProfessional(clinicId, professionalId);
        return schedules.findByClinicIdAndProfessionalId(clinicId, professionalId).stream()
                .sorted(Comparator.comparing(WorkSchedule::getDayOfWeek).thenComparing(WorkSchedule::getStartTime))
                .map(WorkScheduleResponse::from).toList();
    }

    public Professional requireProfessional(UUID clinicId, UUID professionalId) {
        return professionals.findByIdAndClinicId(professionalId, clinicId)
                .orElseThrow(() -> new NotFoundException("Profissional não encontrado nesta clínica."));
    }

    public boolean offersService(UUID clinicId, UUID professionalId, UUID serviceId) {
        return links.existsByClinicIdAndProfessionalIdAndServiceId(clinicId, professionalId, serviceId);
    }

    /** Serviços de vários profissionais numa query só (evita N+1). */
    public Map<UUID, List<ServiceResponse>> servicesByProfessional(UUID clinicId, Collection<UUID> professionalIds) {
        if (professionalIds.isEmpty()) {
            return Map.of();
        }
        return links.findWithServices(clinicId, professionalIds).stream()
                .collect(Collectors.groupingBy(ProfessionalServiceLink::getProfessionalId,
                        Collectors.mapping(l -> ServiceResponse.from(l.getService()), Collectors.toList())));
    }
}
