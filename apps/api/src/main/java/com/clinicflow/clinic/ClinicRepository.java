package com.clinicflow.clinic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Repository do Spring Data: basta declarar a interface e o Spring gera a
 * implementação, inclusive das queries derivadas do nome do método
 * (findAllByOrderByNameAsc vira "select ... order by name asc").
 * Equivale a um Repository<Clinic> do TypeORM.
 */
public interface ClinicRepository extends JpaRepository<Clinic, UUID> {

    List<Clinic> findAllByOrderByNameAsc();
}
