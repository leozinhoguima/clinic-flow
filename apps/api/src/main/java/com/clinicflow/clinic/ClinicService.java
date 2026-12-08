package com.clinicflow.clinic;

import com.clinicflow.clinic.ClinicDtos.ClinicResponse;
import com.clinicflow.clinic.ClinicDtos.ClinicSettingsResponse;
import com.clinicflow.clinic.ClinicDtos.UnitResponse;
import com.clinicflow.clinic.ClinicDtos.UpdateClinicSettingsRequest;
import com.clinicflow.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * @Service = classe de regra de negócio gerenciada pelo Spring (como @Injectable no Nest).
 * As dependências chegam pelo construtor (injeção de dependência).
 */
@Service
@Transactional(readOnly = true)
public class ClinicService {

    private final ClinicRepository clinics;
    private final UnitRepository units;

    public ClinicService(ClinicRepository clinics, UnitRepository units) {
        this.clinics = clinics;
        this.units = units;
    }

    /** Lista para o seletor de clínica. Único endpoint que não exige X-Clinic-Id. */
    public List<ClinicResponse> listClinics() {
        return clinics.findAllByOrderByNameAsc().stream()
                .map(c -> new ClinicResponse(c.getId(), c.getName(), c.getSlug(), c.getCancellationMinHours(),
                        units.findByClinicIdOrderByNameAsc(c.getId()).stream().map(UnitResponse::from).toList()))
                .toList();
    }

    public Clinic requireClinic(UUID clinicId) {
        return clinics.findById(clinicId).orElseThrow(() -> new NotFoundException("Clínica não encontrada."));
    }

    public List<UnitResponse> listUnits(UUID clinicId) {
        return units.findByClinicIdOrderByNameAsc(clinicId).stream().map(UnitResponse::from).toList();
    }

    public Unit requireUnit(UUID clinicId, UUID unitId) {
        return units.findByIdAndClinicId(unitId, clinicId)
                .orElseThrow(() -> new NotFoundException("Unidade não encontrada nesta clínica."));
    }

    public ClinicSettingsResponse getSettings(UUID clinicId) {
        return ClinicSettingsResponse.from(requireClinic(clinicId));
    }

    @Transactional
    public ClinicSettingsResponse updateSettings(UUID clinicId, UpdateClinicSettingsRequest request) {
        Clinic clinic = requireClinic(clinicId);
        // Sem save(): dentro de uma transação, o Hibernate detecta a alteração
        // na entidade carregada ("dirty checking") e faz o UPDATE no commit.
        clinic.changeCancellationMinHours(request.cancellationMinHours());
        return ClinicSettingsResponse.from(clinic);
    }
}
