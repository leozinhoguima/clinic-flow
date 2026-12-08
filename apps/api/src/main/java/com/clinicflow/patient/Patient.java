package com.clinicflow.patient;

import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patients")
public class Patient extends BaseEntity {

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private UUID clinicId;

    @Column(nullable = false, length = 120)
    private String name;

    /** Só dígitos. Nunca sai da API sem máscara. */
    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_plan_id")
    private InsurancePlan insurancePlan;

    @Column(name = "insurance_member_number", length = 40)
    private String insuranceMemberNumber;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Patient() {
    }

    public Patient(UUID clinicId, String name, String cpf, LocalDate birthDate, String phone, String email,
                   InsurancePlan insurancePlan, String insuranceMemberNumber) {
        this.clinicId = clinicId;
        this.name = name;
        this.cpf = cpf;
        this.birthDate = birthDate;
        this.phone = phone;
        this.email = email;
        this.insurancePlan = insurancePlan;
        this.insuranceMemberNumber = insuranceMemberNumber;
    }

    public UUID getClinicId() { return clinicId; }
    public String getName() { return name; }
    public String getCpf() { return cpf; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public InsurancePlan getInsurancePlan() { return insurancePlan; }
    public String getInsuranceMemberNumber() { return insuranceMemberNumber; }
    public Instant getCreatedAt() { return createdAt; }
}
