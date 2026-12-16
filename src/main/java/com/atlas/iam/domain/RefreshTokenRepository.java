package com.atlas.iam.domain;

// Importamos librerias
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Contrato de almacenamiento de refresh tokens. */
public interface RefreshTokenRepository {

    /** Guarda un token nuevo o actualiza uno existente. */
    RefreshToken save(RefreshToken token);

    /**
     * Busca por hash y BLOQUEA la fila hasta que termine la transacción. Evita que
     * dos peticiones simultáneas canjeen el mismo token (una carrera que
     * permitiría duplicar una sesión). Debe llamarse dentro de una transacción.
     */
    Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash);

    /** Revoca todos los tokens vigentes de una familia. Devuelve cuántos afectó. */
    int revokeFamily(UUID familyId, Instant now);

    /** Revoca todos los tokens vigentes de un usuario (cerrar todas las sesiones). */
    int revokeAllByUser(UUID userId, Instant now);
}