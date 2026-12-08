package com.clinicflow.professional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProfessionalRepository extends JpaRepository<Professional, UUID> {

    @EntityGraph(attributePaths = "specialty")
    List<Professional> findByClinicIdAndActiveTrueOrderByNameAsc(UUID clinicId);

    @EntityGraph(attributePaths = "specialty")
    List<Professional> findByClinicIdAndIdIn(UUID clinicId, Collection<UUID> ids);

    @EntityGraph(attributePaths = "specialty")
    Optional<Professional> findByIdAndClinicId(UUID id, UUID clinicId);
}
