package com.clinicflow.catalog;

import com.clinicflow.catalog.CatalogDtos.InsurancePlanResponse;
import com.clinicflow.catalog.CatalogDtos.ServiceResponse;
import com.clinicflow.catalog.CatalogDtos.SpecialtyResponse;
import com.clinicflow.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final SpecialtyRepository specialties;
    private final MedicalServiceRepository services;
    private final InsurancePlanRepository insurancePlans;

    public CatalogService(SpecialtyRepository specialties, MedicalServiceRepository services,
                          InsurancePlanRepository insurancePlans) {
        this.specialties = specialties;
        this.services = services;
        this.insurancePlans = insurancePlans;
    }

    public List<SpecialtyResponse> listSpecialties(UUID clinicId) {
        return specialties.findByClinicIdOrderByNameAsc(clinicId).stream().map(SpecialtyResponse::from).toList();
    }

    public List<ServiceResponse> listServices(UUID clinicId) {
        return services.findByClinicIdAndActiveTrueOrderByNameAsc(clinicId).stream().map(ServiceResponse::from).toList();
    }

    public List<InsurancePlanResponse> listInsurancePlans(UUID clinicId) {
        return insurancePlans.findByClinicIdOrderByNameAsc(clinicId).stream().map(InsurancePlanResponse::from).toList();
    }

    public MedicalService requireService(UUID clinicId, UUID serviceId) {
        return services.findByIdAndClinicId(serviceId, clinicId)
                .orElseThrow(() -> new NotFoundException("Serviço não encontrado nesta clínica."));
    }

    /** Convênio é opcional: nulo significa atendimento particular. */
    public InsurancePlan findInsurancePlanOrNull(UUID clinicId, UUID insurancePlanId) {
        if (insurancePlanId == null) {
            return null;
        }
        return insurancePlans.findByIdAndClinicId(insurancePlanId, clinicId)
                .orElseThrow(() -> new NotFoundException("Convênio não encontrado nesta clínica."));
    }
}
