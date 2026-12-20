package com.atlas.iam.infrastructure.web;

// Importamos librerias
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Defensa contra CSRF: si la petición declara un origen (los navegadores siempre lo
 * hacen en un POST), debe estar en la lista permitida. Sin Origin (curl, otros
 * clientes que no son navegadores) se acepta: un atacante no puede quitar ese
 * encabezado desde una página web.
 */
@Component
class OriginGuard {

    private final Set<String> allowedOrigins;

    OriginGuard(WebProperties properties) {
        this.allowedOrigins = Set.copyOf(properties.allowedOrigins());
    }

    void check(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !allowedOrigins.contains(origin)) {
            // Se traduce a 403 con el mismo formato de error de siempre
            throw new AccessDeniedException("Origen no permitido");
        }
    }
}