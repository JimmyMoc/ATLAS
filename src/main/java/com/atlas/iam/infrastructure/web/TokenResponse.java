package com.atlas.iam.infrastructure.web;

// Importamos librerias
import com.atlas.iam.application.LoginResult;
import java.time.Instant;

/** Respuesta de login y refresh: los dos tokens y cuándo vence cada uno. */
public record TokenResponse(
        String accessToken,
        String tokenType,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt) {

    public static TokenResponse from(LoginResult result) {
        return new TokenResponse(
                result.accessToken().value(),
                "Bearer",
                result.accessToken().expiresAt(),
                result.refreshToken(),
                result.refreshTokenExpiresAt());
    }
}