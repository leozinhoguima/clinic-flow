package com.clinicflow.patient;

import com.clinicflow.patient.PatientDtos.CreatePatientRequest;
import com.clinicflow.patient.PatientDtos.PatientResponse;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/patients")
@Tag(name = "Pacientes")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Busca pacientes por nome ou CPF (até 30 resultados). CPF sempre mascarado.")
    public List<PatientResponse> search(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                        @RequestParam(name = "q", required = false) String q) {
        return service.search(clinicId, q);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe de um paciente")
    public PatientResponse get(@RequestHeader(ClinicHeader.NAME) UUID clinicId, @PathVariable UUID id) {
        return service.get(clinicId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um paciente (CPF validado pelos dígitos verificadores)")
    public PatientResponse create(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                  @Valid @RequestBody CreatePatientRequest request) {
        return service.create(clinicId, request);
    }
}
