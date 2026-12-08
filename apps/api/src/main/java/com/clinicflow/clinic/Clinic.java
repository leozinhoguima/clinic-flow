package com.clinicflow.clinic;

import com.clinicflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Clínica = "tenant" (empresa). Todos os outros dados pertencem a uma clínica. */
@Entity
@Table(name = "clinics")
public class Clinic extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60, unique = true)
    private String slug;

    @Column(name = "cancellation_min_hours", nullable = false)
    private int cancellationMinHours;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Clinic() {
        // exigido pelo JPA
    }

    public Clinic(UUID id, String name, String slug, int cancellationMinHours) {
        super(id);
        this.name = name;
        this.slug = slug;
        this.cancellationMinHours = cancellationMinHours;
    }

    public String getName() { return name; }
    public String getSlug() { return slug; }
    public int getCancellationMinHours() { return cancellationMinHours; }
    public Instant getCreatedAt() { return createdAt; }

    public void changeCancellationMinHours(int hours) {
        this.cancellationMinHours = hours;
    }
}
