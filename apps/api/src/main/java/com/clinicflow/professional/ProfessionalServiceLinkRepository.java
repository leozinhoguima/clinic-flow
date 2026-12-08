package com.clinicflow.professional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProfessionalServiceLinkRepository
        extends JpaRepository<ProfessionalServiceLink, ProfessionalServiceLink.Key> {

    /** JPQL: consulta escrita sobre as ENTIDADES (não as tabelas); "join fetch" carrega junto. */
    @Query("""
            select l from ProfessionalServiceLink l
              join fetch l.service s
              join fetch s.specialty
            where l.clinicId = :clinicId and l.professionalId in :professionalIds and s.active = true
            order by s.name
            """)
    List<ProfessionalServiceLink> findWithServices(@Param("clinicId") UUID clinicId,
                                                   @Param("professionalIds") Collection<UUID> professionalIds);

    boolean existsByClinicIdAndProfessionalIdAndServiceId(UUID clinicId, UUID professionalId, UUID serviceId);
}
