package com.clinicflow.professional;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, UUID> {

    List<WorkSchedule> findByClinicIdAndProfessionalIdAndUnitIdAndDayOfWeek(
            UUID clinicId, UUID professionalId, UUID unitId, int dayOfWeek);

    List<WorkSchedule> findByClinicIdAndUnitIdAndDayOfWeek(UUID clinicId, UUID unitId, int dayOfWeek);

    List<WorkSchedule> findByClinicIdAndProfessionalId(UUID clinicId, UUID professionalId);
}
