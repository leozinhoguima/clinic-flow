package com.clinicflow.agenda;

import com.clinicflow.agenda.AgendaDtos.AgendaDayResponse;
import com.clinicflow.shared.web.ClinicHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/agenda")
@Tag(name = "Agenda", description = "Agenda do dia de uma unidade (tela principal)")
public class AgendaController {

    private final AgendaService service;

    public AgendaController(AgendaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Agenda de uma unidade num dia LOCAL, com a grade de cada profissional")
    public AgendaDayResponse day(@RequestHeader(ClinicHeader.NAME) UUID clinicId,
                                 @RequestParam UUID unitId,
                                 @Parameter(description = "Dia LOCAL da unidade (AAAA-MM-DD). Vazio = hoje na unidade.")
                                 @RequestParam(required = false) LocalDate date,
                                 @RequestParam(required = false) UUID specialtyId) {
        return service.day(clinicId, unitId, date, specialtyId);
    }
}
