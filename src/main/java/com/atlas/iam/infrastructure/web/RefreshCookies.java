package com.atlas.iam.infrastructure.web;

// Importamos librerias
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Construye la cookie que transporta el refresh token (y la que la borra). */
@Component
@EnableConfigurationProperties(WebProperties.class)
class RefreshCookies {

    static final String NAME = "atlas_refresh";
    // La cookie solo se envía a las rutas de autenticación, no a toda la API
    private static final String PATH = "/api/v1/auth";

    private final WebProperties properties;
    private final Clock clock;

    RefreshCookies(WebProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /** Cookie con el refresh token, que caduca cuando caduca el token. */
    ResponseCookie issue(String refreshToken, Instant expiresAt) {
        Duration remaining = Duration.between(clock.instant(), expiresAt);
        if (remaining.isNegative()) {
            remaining = Duration.ZERO;
        }
        return base(refreshToken).maxAge(remaining).build();
    }

    /** Cookie vacía y ya caducada: el navegador la elimina. */
    ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)                              // JavaScript no puede leerla
                .secure(properties.refreshCookieSecure())    // solo por HTTPS
                .sameSite("Strict")                          // no se envía desde otros sitios
                .path(PATH);
    }
}