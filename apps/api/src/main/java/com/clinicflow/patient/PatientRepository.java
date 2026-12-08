package com.clinicflow.patient;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    /** Busca por parte do nome (sem diferenciar maiúsculas) ou por parte do CPF. */
    @EntityGraph(attributePaths = "insurancePlan")
    @Query("""
            select p from Patient p
            where p.clinicId = :clinicId
              and (lower(p.name) like lower(concat('%', :term, '%'))
                   or (:cpfDigits <> '' and p.cpf like concat('%', :cpfDigits, '%')))
            order by p.name
            """)
    List<Patient> search(@Param("clinicId") UUID clinicId, @Param("term") String term,
                         @Param("cpfDigits") String cpfDigits, Limit limit);

    @EntityGraph(attributePaths = "insurancePlan")
    List<Patient> findByClinicIdOrderByNameAsc(UUID clinicId, Limit limit);

    @EntityGraph(attributePaths = "insurancePlan")
    Optional<Patient> findByIdAndClinicId(UUID id, UUID clinicId);

    boolean existsByClinicIdAndCpf(UUID clinicId, String cpf);
}
