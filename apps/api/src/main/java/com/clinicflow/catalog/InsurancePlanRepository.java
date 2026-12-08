package com.clinicflow.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InsurancePlanRepository extends JpaRepository<InsurancePlan, UUID> {

    List<InsurancePlan> findByClinicIdOrderByNameAsc(UUID clinicId);

    Optional<InsurancePlan> findByIdAndClinicId(UUID id, UUID clinicId);
}
