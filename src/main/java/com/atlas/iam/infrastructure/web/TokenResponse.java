package com.atlas.iam.infrastructure.web;

// Importamos librerias
import com.atlas.iam.application.LoginResult;
import java.time.Instant;

/**
 * Respuesta de login y refresh: solo el access token. El refresh token viaja
 * aparte, en una cookie HttpOnly que el JavaScript de la página no puede leer.
 */
public record TokenResponse(String accessToken, String tokenType, Instant accessTokenExpiresAt) {

    public static TokenResponse from(LoginResult result) {
        return new TokenResponse(
                result.accessToken().value(),
                "Bearer",
                result.accessToken().expiresAt());
    }
}