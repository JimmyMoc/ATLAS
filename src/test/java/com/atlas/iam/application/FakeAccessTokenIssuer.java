package com.atlas.iam.application;

// Importamos las librerias
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Emisor de tokens falso: devuelve un texto reconocible en lugar de un JWT. */
final class FakeAccessTokenIssuer implements AccessTokenIssuer {

    private static final Instant ISSUED_AT = Instant.parse("2026-12-15T12:00:00Z");

    @Override
    public AccessToken issue(UUID userId, List<String> authenticationMethods) {
        return new AccessToken("jwt-" + userId, ISSUED_AT.plus(Duration.ofMinutes(15)));
    }
}