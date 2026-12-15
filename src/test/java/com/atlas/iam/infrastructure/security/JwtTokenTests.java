package com.atlas.iam.infrastructure.security;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.application.AccessToken;
import com.atlas.iam.application.AccessTokenIssuer;
import com.nimbusds.jose.jwk.RSAKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Pruebas unitarias de emisión y validación de JWT:
 * construyen las piezas llamando directamente a los métodos de JwtConfig.
 */

class JwtTokenTests {

    private final JwtProperties properties =
            new JwtProperties("atlas", "atlas-api", Duration.ofMinutes(15));

    private JwtConfig config;
    private RSAKey key;
    private JwtDecoder decoder;
    private AccessTokenIssuer issuer;

    @BeforeEach
    void setUp() {
        config = new JwtConfig();
        key = config.jwtSigningKey();
        decoder = config.jwtDecoder(key, properties);
        issuer = new NimbusAccessTokenIssuer(config.jwtEncoder(key), properties, Clock.systemUTC());
    }

    @Test
    void issuedTokenIsValidAndCarriesExpectedClaims() {
        UUID userId = UUID.randomUUID();

        AccessToken token = issuer.issue(userId, List.of("pwd"));
        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo(userId.toString());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("atlas");
        assertThat(jwt.getAudience()).containsExactly("atlas-api");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getClaimAsStringList("amr")).containsExactly("pwd");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
                .isEqualTo(Duration.ofMinutes(15));
        // la cabecera lleva el identificador de la clave usada
        assertThat(jwt.getHeaders().get("kid")).isEqualTo(key.getKeyID());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtConfig otherConfig = new JwtConfig();
        RSAKey otherKey = otherConfig.jwtSigningKey();
        AccessTokenIssuer attacker = new NimbusAccessTokenIssuer(
                otherConfig.jwtEncoder(otherKey), properties, Clock.systemUTC());

        String forged = attacker.issue(UUID.randomUUID(), List.of("pwd")).value();

        // firmado con una clave que el decodificador no reconoce
        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = issuer.issue(UUID.randomUUID(), List.of("pwd")).value();
        String[] parts = token.split("\\.");
        // se reemplaza la firma por una falsa de la misma longitud
        String tampered = parts[0] + "." + parts[1] + "." + "A".repeat(parts[2].length());

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        // Reloj dos horas en el pasado: el token nace ya vencido
        // (Spring tolera 60 segundos de desfase, por eso se usa un margen grande)
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        AccessTokenIssuer oldIssuer = new NimbusAccessTokenIssuer(config.jwtEncoder(key), properties, past);

        String expired = oldIssuer.issue(UUID.randomUUID(), List.of("pwd")).value();

        assertThatThrownBy(() -> decoder.decode(expired)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenForAnotherAudienceIsRejected() {
        JwtProperties otherAudience = new JwtProperties("atlas", "otra-api", Duration.ofMinutes(15));
        AccessTokenIssuer other = new NimbusAccessTokenIssuer(
                config.jwtEncoder(key), otherAudience, Clock.systemUTC());

        String token = other.issue(UUID.randomUUID(), List.of("pwd")).value();

        // firma válida, pero emitido para otro sistema
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }
}