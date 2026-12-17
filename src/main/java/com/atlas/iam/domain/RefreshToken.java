package com.atlas.iam.domain;

// Importamos librerias
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Un refresh token emitido a un usuario.
 * Solo guarda el HASH del token, nunca el valor que recibe el cliente.
 * Todos los tokens derivados de un mismo login comparten familyId. Cada vez que
 * se usa un token se "rota": se revoca y apunta (replacedBy) al que lo sustituye.
 */

public final class RefreshToken {

    // Límites de las columnas ip_address y user_agent
    private static final int MAX_IP_LENGTH = 45;
    private static final int MAX_USER_AGENT_LENGTH = 255;

    private final UUID id;
    private final UUID familyId;
    private final UUID userId;
    private final String tokenHash;
    private final Instant issuedAt;
    private final Instant expiresAt;
    private Instant revokedAt;   // null = no revocado
    private UUID replacedBy;     // null = no se ha rotado
    private final String ipAddress;
    private final String userAgent;

    private RefreshToken(UUID id, UUID familyId, UUID userId, String tokenHash,
                         Instant issuedAt, Instant expiresAt, Instant revokedAt,
                         UUID replacedBy, String ipAddress, String userAgent) {
        this.id = Objects.requireNonNull(id, "id");
        this.familyId = Objects.requireNonNull(familyId, "familyId");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.revokedAt = revokedAt;
        this.replacedBy = replacedBy;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    /**
     * Emite un token nuevo. En un login nuevo se pasa un familyId nuevo; al
     * rotar se reutiliza el de la familia existente.
     */

    public static RefreshToken issue(UUID userId, UUID familyId, String tokenHash,
                                     Instant now, Duration ttl,
                                     String ipAddress, String userAgent) {
        return new RefreshToken(UUID.randomUUID(), familyId, userId, tokenHash,
                now, now.plus(ttl), null, null,
                truncate(ipAddress, MAX_IP_LENGTH),
                truncate(userAgent, MAX_USER_AGENT_LENGTH));
    }

    /** Reconstruye un token ya guardado (lo usa la capa de persistencia). */
    public static RefreshToken restore(UUID id, UUID familyId, UUID userId, String tokenHash,
                                       Instant issuedAt, Instant expiresAt, Instant revokedAt,
                                       UUID replacedBy, String ipAddress, String userAgent) {
        return new RefreshToken(id, familyId, userId, tokenHash, issuedAt, expiresAt,
                revokedAt, replacedBy, ipAddress, userAgent);
    }

    // Los datos del cliente son externos: se recortan para no exceder la columna
    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    /** ¿Este token ya fue canjeado por uno nuevo? Si reaparece, es señal de robo. */
    public boolean wasRotated() {
        return replacedBy != null;
    }

    /** Vigente: ni revocado ni vencido. */
    public boolean isActive(Instant now) {
        return !isRevoked() && !isExpired(now);
    }

    /** Revoca el token. Es idempotente: conserva la primera fecha de revocación. */
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    /** Marca el token como canjeado: queda revocado y apunta a su sustituto. */
    public void rotatedTo(UUID newTokenId, Instant now) {
        revoke(now);
        this.replacedBy = Objects.requireNonNull(newTokenId, "newTokenId");
    }

    public UUID id() { return id; }
    public UUID familyId() { return familyId; }
    public UUID userId() { return userId; }
    public String tokenHash() { return tokenHash; }
    public Instant issuedAt() { return issuedAt; }
    public Instant expiresAt() { return expiresAt; }
    public Instant revokedAt() { return revokedAt; }
    public UUID replacedBy() { return replacedBy; }
    public String ipAddress() { return ipAddress; }
    public String userAgent() { return userAgent; }
}