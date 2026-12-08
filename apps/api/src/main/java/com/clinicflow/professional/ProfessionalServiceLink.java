package com.clinicflow.professional;

import com.clinicflow.catalog.MedicalService;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/**
 * Liga um profissional aos serviços que ele realiza (tabela professional_services).
 *
 * <p>Mapeada como entidade (e não com {@code @ManyToMany}) porque a tabela tem
 * também a coluna clinic_id, usada nas FKs compostas que impedem misturar
 * dados de clínicas diferentes.
 */
@Entity
@Table(name = "professional_services")
@IdClass(ProfessionalServiceLink.Key.class)
public class ProfessionalServiceLink {

    /** Chave composta (professional_id, service_id). */
    public record Key(UUID professionalId, UUID serviceId) implements Serializable {
        public Key() {
            this(null, null);
        }
    }

    @Id
    @Column(name = "professional_id", nullable = false)
    private UUID professionalId;

    @Id
    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", insertable = false, updatable = false)
    private MedicalService service;

    protected ProfessionalServiceLink() {
    }

    public ProfessionalServiceLink(UUID clinicId, UUID professionalId, UUID serviceId) {
        this.clinicId = clinicId;
        this.professionalId = professionalId;
        this.serviceId = serviceId;
    }

    public UUID getProfessionalId() { return professionalId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getClinicId() { return clinicId; }
    public MedicalService getService() { return service; }
}
