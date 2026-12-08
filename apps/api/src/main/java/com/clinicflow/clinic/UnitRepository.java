package com.clinicflow.clinic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UnitRepository extends JpaRepository<Unit, UUID> {

    List<Unit> findByClinicIdOrderByNameAsc(UUID clinicId);

    Optional<Unit> findByIdAndClinicId(UUID id, UUID clinicId);
}
