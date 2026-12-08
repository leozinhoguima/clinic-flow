package com.clinicflow.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpecialtyRepository extends JpaRepository<Specialty, UUID> {

    List<Specialty> findByClinicIdOrderByNameAsc(UUID clinicId);

    Optional<Specialty> findByIdAndClinicId(UUID id, UUID clinicId);
}
