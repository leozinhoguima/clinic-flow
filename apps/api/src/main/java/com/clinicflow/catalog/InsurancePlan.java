package com.clinicflow.catalog;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/** Convênio / operadora de saúde aceito pela clínica (nomes fictícios). */
@Entity
@Table(name = "insurance_plans")
public class InsurancePlan extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(nullable = false, length = 80)
    private String name;

    protected InsurancePlan() {
    }

    public InsurancePlan(UUID id, UUID clinicId, String name) {
        super(id);
        this.clinicId = clinicId;
        this.name = name;
    }

    public UUID getClinicId() { return clinicId; }
    public String getName() { return name; }
}
