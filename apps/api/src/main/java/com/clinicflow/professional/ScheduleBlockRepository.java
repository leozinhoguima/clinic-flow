package com.clinicflow.professional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, UUID> {

    /** Bloqueios que encostam no período [start, end) (sobreposição de intervalos). */
    @Query("""
            select b from ScheduleBlock b
            where b.clinicId = :clinicId and b.professionalId in :professionalIds
              and b.startsAt < :end and b.endsAt > :start
            """)
    List<ScheduleBlock> findOverlapping(@Param("clinicId") UUID clinicId,
                                        @Param("professionalIds") Collection<UUID> professionalIds,
                                        @Param("start") Instant start,
                                        @Param("end") Instant end);
}
