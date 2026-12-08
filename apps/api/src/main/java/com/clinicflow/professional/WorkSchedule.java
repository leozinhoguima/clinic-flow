package com.clinicflow.professional;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Jornada semanal: em qual dia da semana, unidade e sala o profissional atende.
 * Os horários são LOCAIS da unidade ({@link LocalTime}, sem fuso).
 */
@Entity
@Table(name = "work_schedules")
public class WorkSchedule extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(name = "professional_id", nullable = false)
    private UUID professionalId;

    @Column(name = "unit_id", nullable = false)
    private UUID unitId;

    @Column(name = "room_id")
    private UUID roomId;

    /** ISO-8601: 1 = segunda ... 7 = domingo (igual a {@link DayOfWeek#getValue()}). */
    @Column(name = "day_of_week", nullable = false)
    private int dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "break_start")
    private LocalTime breakStart;

    @Column(name = "break_end")
    private LocalTime breakEnd;

    protected WorkSchedule() {
    }

    public WorkSchedule(UUID clinicId, UUID professionalId, UUID unitId, UUID roomId, DayOfWeek dayOfWeek,
                        LocalTime startTime, LocalTime endTime, LocalTime breakStart, LocalTime breakEnd) {
        this.clinicId = clinicId;
        this.professionalId = professionalId;
        this.unitId = unitId;
        this.roomId = roomId;
        this.dayOfWeek = dayOfWeek.getValue();
        this.startTime = startTime;
        this.endTime = endTime;
        this.breakStart = breakStart;
        this.breakEnd = breakEnd;
    }

    public UUID getClinicId() { return clinicId; }
    public UUID getProfessionalId() { return professionalId; }
    public UUID getUnitId() { return unitId; }
    public Optional<UUID> getRoomId() { return Optional.ofNullable(roomId); }
    public DayOfWeek getDayOfWeek() { return DayOfWeek.of(dayOfWeek); }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public Optional<LocalTime> getBreakStart() { return Optional.ofNullable(breakStart); }
    public Optional<LocalTime> getBreakEnd() { return Optional.ofNullable(breakEnd); }
}
