package com.atlas.iam.infrastructure.persistence;

// Importamos librerias
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

// Molde para JPA: no tiene reglas de negocio. Las reglas están en User (dominio).

@Entity
@Table(name = "app_user")
public class UserJpaEntity {

    @Id
    private UUID id;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected UserJpaEntity() {
        // requerido por JPA
    }

    /** Crea una entidad nueva a partir de un usuario del dominio. */
    static UserJpaEntity from(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.id = user.id();
        entity.email = user.email();
        entity.updateFrom(user);
        return entity;
    }

    /** Copia los datos que SÍ pueden cambiar desde el usuario del dominio. */
    void updateFrom(User user) {
        this.passwordHash = user.passwordHash();
        this.status = user.status();
        this.failedAttempts = user.failedAttempts();
        this.lockedUntil = user.lockedUntil();
    }

    /** Convierte la fila de la base en un User del dominio (usa User.restore). */
    User toDomain() {
        return User.restore(id, email, passwordHash, status, failedAttempts, lockedUntil, version);
    }

    // Se ejecuta automáticamente justo antes del INSERT
    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    // Se ejecuta automáticamente justo antes de cada UPDATE
    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}