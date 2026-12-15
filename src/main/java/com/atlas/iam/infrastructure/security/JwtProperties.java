package com.atlas.iam.infrastructure.security;

// Importamos librerias
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Valores de atlas.security.jwt en application.yml. Spring los lee y los
 * entrega ya convertidos (por ejemplo "15m" pasa a ser una Duration).
 */

@ConfigurationProperties(prefix = "atlas.security.jwt")
public record JwtProperties(String issuer, String audience, Duration accessTokenTtl) {

    public JwtProperties {
        // La aplicación se niega a arrancar si la configuración está incompleta
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException("atlas.security.jwt.issuer es obligatorio");
        }
        if (audience == null || audience.isBlank()) {
            throw new IllegalArgumentException("atlas.security.jwt.audience es obligatorio");
        }
        if (accessTokenTtl == null || accessTokenTtl.isNegative() || accessTokenTtl.isZero()) {
            throw new IllegalArgumentException("atlas.security.jwt.access-token-ttl debe ser positivo");
        }
    }
}