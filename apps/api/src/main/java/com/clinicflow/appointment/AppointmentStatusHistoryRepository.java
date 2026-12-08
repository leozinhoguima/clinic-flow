package com.clinicflow.appointment;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AppointmentStatusHistoryRepository extends JpaRepository<AppointmentStatusHistory, UUID> {

    List<AppointmentStatusHistory> findByClinicIdAndAppointmentIdOrderByChangedAtAsc(UUID clinicId, UUID appointmentId);

    List<AppointmentStatusHistory> findByClinicIdOrderByChangedAtDesc(UUID clinicId, Limit limit);
}
