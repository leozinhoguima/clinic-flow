package com.clinicflow.catalog;

import com.clinicflow.catalog.CatalogDtos.InsurancePlanResponse;
import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.catalog.CatalogDtos.SpecialtyResponse;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name = "Catálogo", description = "Especialidades, serviços e convênios")
public class CatalogController {

    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/specialties")
    @Operation(summary = "Lista as especialidades da clínica")
    public List<SpecialtyResponse> specialties(@RequestHeader(ClinicHeader.NAME) UUID clinicId) {
        return service.listSpecialties(clinicId);
    }

    @GetMapping("/services")
    @Operation(summary = "Lista os serviços/procedimentos, com preço (centavos) e duração")
    public List<ServiceResponse> services(@RequestHeader(ClinicHeader.NAME) UUID clinicId) {
        return service.listServices(clinicId);
    }

    @GetMapping("/insurance-plans")
    @Operation(summary = "Lista os convênios aceitos pela clínica")
    public List<InsurancePlanResponse> insurancePlans(@RequestHeader(ClinicHeader.NAME) UUID clinicId) {
        return service.listInsurancePlans(clinicId);
    }
}
