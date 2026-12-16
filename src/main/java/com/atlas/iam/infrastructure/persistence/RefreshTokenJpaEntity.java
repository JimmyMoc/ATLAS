package com.atlas.iam.infrastructure.persistence;

// Importamos librerias
import com.atlas.iam.domain.RefreshToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** La tabla refresh_token vista como clase Java. Sin reglas de negocio. */
@Entity
@Table(name = "refresh_token")
public class RefreshTokenJpaEntity {

    @Id
    private UUID id;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    // Solo el id: la clave foránea la garantiza la base de datos
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by")
    private UUID replacedBy;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    protected RefreshTokenJpaEntity() {
        // requerido por JPA
    }

    static RefreshTokenJpaEntity from(RefreshToken token) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.id = token.id();
        entity.familyId = token.familyId();
        entity.userId = token.userId();
        entity.tokenHash = token.tokenHash();
        entity.issuedAt = token.issuedAt();
        entity.expiresAt = token.expiresAt();
        entity.ipAddress = token.ipAddress();
        entity.userAgent = token.userAgent();
        entity.updateFrom(token);
        return entity;
    }

    /** Solo la revocación y la rotación pueden cambiar después de crearse. */
    void updateFrom(RefreshToken token) {
        this.revokedAt = token.revokedAt();
        this.replacedBy = token.replacedBy();
    }

    RefreshToken toDomain() {
        return RefreshToken.restore(id, familyId, userId, tokenHash, issuedAt, expiresAt,
                revokedAt, replacedBy, ipAddress, userAgent);
    }
}