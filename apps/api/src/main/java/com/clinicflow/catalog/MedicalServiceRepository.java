package com.clinicflow.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicalServiceRepository extends JpaRepository<MedicalService, UUID> {

    /** @EntityGraph carrega a especialidade junto (evita o problema N+1). */
    @EntityGraph(attributePaths = "specialty")
    List<MedicalService> findByClinicIdAndActiveTrueOrderByNameAsc(UUID clinicId);

    @EntityGraph(attributePaths = "specialty")
    Optional<MedicalService> findByIdAndClinicId(UUID id, UUID clinicId);
}
