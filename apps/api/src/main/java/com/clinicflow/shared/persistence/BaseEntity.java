package com.clinicflow.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.util.Objects;
import java.util.UUID;

/**
 * Base de todas as entidades: id UUID gerado na aplicação (não no banco).
 *
 * <p>Gerar o id no construtor deixa a entidade com identidade desde o
 * nascimento (útil para o seed com ids fixos e para montar relacionamentos
 * antes de salvar). Como o id já vem preenchido, o Spring Data não teria como
 * saber se o objeto é novo; por isso implementamos {@link Persistable}: o
 * {@code save()} chama {@code persist} (INSERT direto) em vez de
 * {@code merge} (SELECT + INSERT).
 */
@MappedSuperclass
public abstract class BaseEntity implements Persistable<UUID> {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Transient
    private boolean isNew = true;

    protected BaseEntity() {
        this(UUID.randomUUID());
    }

    protected BaseEntity(UUID id) {
        this.id = Objects.requireNonNull(id);
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || org.hibernate.Hibernate.getClass(this) != org.hibernate.Hibernate.getClass(o)) return false;
        return id.equals(((BaseEntity) o).getId());
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
