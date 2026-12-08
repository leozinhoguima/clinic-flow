package com.clinicflow.clinic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * DTOs da feature de clínicas. Records do Java são classes imutáveis com
 * construtor, getters, equals/hashCode e toString gerados (como um "type" do TS).
 */
public final class ClinicDtos {

    private ClinicDtos() {
    }

    public record UnitResponse(UUID id, String name, String city, String state, String timezone) {
        public static UnitResponse from(Unit u) {
            return new UnitResponse(u.getId(), u.getName(), u.getCity(), u.getState(), u.getZone().getId());
        }
    }

    public record ClinicResponse(UUID id, String name, String slug, int cancellationMinHours, List<UnitResponse> units) {
    }

    public record ClinicSettingsResponse(UUID id, String name, int cancellationMinHours) {
        public static ClinicSettingsResponse from(Clinic c) {
            return new ClinicSettingsResponse(c.getId(), c.getName(), c.getCancellationMinHours());
        }
    }

    public record UpdateClinicSettingsRequest(
            @NotNull(message = "Informe a antecedência mínima em horas")
            @Min(value = 0, message = "A antecedência não pode ser negativa")
            @Max(value = 720, message = "A antecedência máxima é de 720 horas (30 dias)")
            Integer cancellationMinHours) {
    }
}
