package com.clinicflow.catalog;

import com.clinicflow.shared.web.IdName;

import java.util.UUID;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record SpecialtyResponse(UUID id, String name) {
        public static SpecialtyResponse from(Specialty s) {
            return new SpecialtyResponse(s.getId(), s.getName());
        }
    }

    /** Preço em centavos: o front formata como R$. */
    public record ServiceResponse(UUID id, String name, IdName specialty, int durationMinutes, int priceCents) {
        public static ServiceResponse from(MedicalService s) {
            return new ServiceResponse(s.getId(), s.getName(),
                    new IdName(s.getSpecialty().getId(), s.getSpecialty().getName()),
                    s.getDurationMinutes(), s.getPriceCents());
        }
    }

    public record InsurancePlanResponse(UUID id, String name) {
        public static InsurancePlanResponse from(InsurancePlan p) {
            return new InsurancePlanResponse(p.getId(), p.getName());
        }
    }
}
