package com.clinicflow.clinic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoomRepository extends JpaRepository<Room, UUID> {

    Optional<Room> findByIdAndClinicId(UUID id, UUID clinicId);

    List<Room> findByClinicIdAndIdIn(UUID clinicId, Collection<UUID> ids);
}
