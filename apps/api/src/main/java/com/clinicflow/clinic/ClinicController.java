package com.clinicflow.clinic;

import com.clinicflow.clinic.ClinicDtos.ClinicResponse;
import com.clinicflow.clinic.ClinicDtos.ClinicSettingsResponse;
import com.clinicflow.clinic.ClinicDtos.UnitResponse;
import com.clinicflow.clinic.ClinicDtos.UpdateClinicSettingsRequest;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * @RestController = @Controller do Nest: recebe HTTP, delega ao service e devolve DTOs.
 * Nenhuma regra de negócio mora aqui.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Clínicas", description = "Clínicas de demonstração, unidades e configurações")
public class ClinicController {

    private final ClinicService service;

    public ClinicController(ClinicService service) {
        this.service = service;
    }

    @GetMapping("/clinics")
    @Operation(summary = "Lista as clínicas (para o seletor). Não exige X-Clinic-Id.")
    public List<ClinicResponse> listClinics() {
        return service.listClinics();
    }

    @GetMapping("/units")
    @Operation(summary = "Lista as unidades da clínica, com o fuso horário de cada uma")
    public List<UnitResponse> listUnits(@RequestHeader(ClinicHeader.NAME) UUID clinicId) {
        return service.listUnits(clinicId);
    }

    @GetMapping("/settings")
    @Operation(summary = "Configurações da clínica (prazo de cancelamento)")
    public ClinicSettingsResponse getSettings(@RequestHeader(ClinicHeader.NAME) UUID clinicId) {
        return service.getSettings(clinicId);
    }

    @PutMapping("/settings")
    @Operation(summary = "Altera a antecedência mínima para cancelar sem ser tardio")
    public ClinicSettingsResponse updateSettings(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                                 @Valid @RequestBody UpdateClinicSettingsRequest request) {
        return service.updateSettings(clinicId, request);
    }
}
