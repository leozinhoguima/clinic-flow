package com.clinicflow.appointment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    @EntityGraph(attributePaths = {"unit", "professional", "professional.specialty", "room", "patient",
            "patient.insurancePlan", "service", "insurancePlan"})
    Optional<Appointment> findByIdAndClinicId(UUID id, UUID clinicId);

    Optional<Appointment> findFirstByClinicIdAndRescheduledFromId(UUID clinicId, UUID rescheduledFromId);

    /**
     * Agendamentos de uma unidade que encostam no período [start, end).
     * Usamos sobreposição (e não só "começa no dia") para não perder uma consulta
     * que atravessa a meia-noite.
     */
    @EntityGraph(attributePaths = {"professional", "room", "patient", "service", "insurancePlan"})
    @Query("""
            select a from Appointment a
            where a.clinicId = :clinicId and a.unit.id = :unitId
              and a.startsAt < :end and a.endsAt > :start
              and a.status in :statuses
            order by a.startsAt
            """)
    List<Appointment> findForUnit(@Param("clinicId") UUID clinicId, @Param("unitId") UUID unitId,
                                  @Param("start") Instant start, @Param("end") Instant end,
                                  @Param("statuses") Collection<AppointmentStatus> statuses);

    /** Horários ocupados de um profissional no período (em qualquer unidade). */
    @Query("""
            select a from Appointment a
            where a.clinicId = :clinicId and a.professional.id = :professionalId
              and a.startsAt < :end and a.endsAt > :start
              and a.status in :statuses
            """)
    List<Appointment> findForProfessional(@Param("clinicId") UUID clinicId,
                                          @Param("professionalId") UUID professionalId,
                                          @Param("start") Instant start, @Param("end") Instant end,
                                          @Param("statuses") Collection<AppointmentStatus> statuses);

    /**
     * SQL puro (nativeQuery): usa exatamente a mesma expressão da constraint de
     * exclusão do banco, tstzrange(...) && tstzrange(...), para a validação da API
     * e a do banco nunca discordarem.
     */
    @Query(value = """
            select exists (
              select 1 from appointments a
              where a.clinic_id = :clinicId and a.professional_id = :professionalId
                and a.status in ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO')
                and tstzrange(a.starts_at, a.ends_at, '[)') && tstzrange(:start, :end, '[)')
            )
            """, nativeQuery = true)
    boolean professionalHasOverlap(@Param("clinicId") UUID clinicId, @Param("professionalId") UUID professionalId,
                                   @Param("start") Instant start, @Param("end") Instant end);

    @Query(value = """
            select exists (
              select 1 from appointments a
              where a.clinic_id = :clinicId and a.room_id = :roomId
                and a.status in ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO')
                and tstzrange(a.starts_at, a.ends_at, '[)') && tstzrange(:start, :end, '[)')
            )
            """, nativeQuery = true)
    boolean roomHasOverlap(@Param("clinicId") UUID clinicId, @Param("roomId") UUID roomId,
                           @Param("start") Instant start, @Param("end") Instant end);

    /** Um paciente também não pode estar em duas consultas ao mesmo tempo. */
    @Query(value = """
            select exists (
              select 1 from appointments a
              where a.clinic_id = :clinicId and a.patient_id = :patientId
                and a.status in ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO')
                and tstzrange(a.starts_at, a.ends_at, '[)') && tstzrange(:start, :end, '[)')
            )
            """, nativeQuery = true)
    boolean patientHasOverlap(@Param("clinicId") UUID clinicId, @Param("patientId") UUID patientId,
                              @Param("start") Instant start, @Param("end") Instant end);

    List<Appointment> findByClinicIdAndIdIn(UUID clinicId, Collection<UUID> ids);
}
