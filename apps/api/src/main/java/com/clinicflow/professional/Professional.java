package com.clinicflow.professional;

import com.clinicflow.catalog.Specialty;
import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/** Médico ou outro profissional de saúde. */
@Entity
@Table(name = "professionals")
public class Professional extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "specialty_id", nullable = false)
    private Specialty specialty;

    @Column(nullable = false, length = 120)
    private String name;

    /** Conselho de classe: CRM, CRO, CREFITO... */
    @Column(nullable = false, length = 10)
    private String council;

    @Column(name = "council_number", nullable = false, length = 20)
    private String councilNumber;

    @Column(name = "council_state", nullable = false, length = 2)
    private String councilState;

    @Column(nullable = false)
    private boolean active = true;

    protected Professional() {
    }

    public Professional(UUID id, UUID clinicId, Specialty specialty, String name,
                        String council, String councilNumber, String councilState) {
        super(id);
        this.clinicId = clinicId;
        this.specialty = specialty;
        this.name = name;
        this.council = council;
        this.councilNumber = councilNumber;
        this.councilState = councilState;
    }

    public UUID getClinicId() { return clinicId; }
    public Specialty getSpecialty() { return specialty; }
    public String getName() { return name; }
    public String getCouncil() { return council; }
    public String getCouncilNumber() { return councilNumber; }
    public String getCouncilState() { return councilState; }
    public boolean isActive() { return active; }

    /** Ex.: "CRM/SP 142.890". */
    public String getRegistration() {
        return council + "/" + councilState + " " + councilNumber;
    }
}
