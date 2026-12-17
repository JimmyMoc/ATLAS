package com.atlas.iam.application;

// Importamos librerias
import java.time.Duration;

/**
 * Reglas configurables de autenticación: cuántos intentos fallidos se toleran,
 * cuánto dura el bloqueo y cuánto vive un refresh token.
 */

public record AuthPolicy(int maxFailedAttempts, Duration lockDuration, Duration refreshTokenTtl) {

    public AuthPolicy {
        if (maxFailedAttempts < 1) {
            throw new IllegalArgumentException("max-failed-attempts debe ser al menos 1");
        }
        if (lockDuration == null || lockDuration.isNegative() || lockDuration.isZero()) {
            throw new IllegalArgumentException("lock-duration debe ser positivo");
        }
        if (refreshTokenTtl == null || refreshTokenTtl.isNegative() || refreshTokenTtl.isZero()) {
            throw new IllegalArgumentException("refresh-token-ttl debe ser positivo");
        }
    }
}