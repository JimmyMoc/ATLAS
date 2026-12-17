package com.atlas.iam.application;

// Importamos librerias
import java.time.Instant;

/**
 * Respuesta de un login correcto. refreshToken es el valor en claro: es la
 * única vez que existe fuera de la base (allí solo queda su hash).
 */

public record LoginResult(AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
}
