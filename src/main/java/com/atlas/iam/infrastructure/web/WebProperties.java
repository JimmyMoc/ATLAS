package com.atlas.iam.infrastructure.web;

// Importamos librerias
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Valores de atlas.security.web en application.yml. */
@ConfigurationProperties(prefix = "atlas.security.web")
public record WebProperties(boolean refreshCookieSecure, List<String> allowedOrigins) {

    public WebProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}