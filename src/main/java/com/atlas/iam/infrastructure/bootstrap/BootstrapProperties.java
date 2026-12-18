package com.atlas.iam.infrastructure.bootstrap;

// Importamos librerias
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Usuario inicial, tomado de la configuración. Ambos valores son opcionales.
 * Variables de entorno equivalentes: ATLAS_BOOTSTRAP_ADMIN_EMAIL y
 * ATLAS_BOOTSTRAP_ADMIN_PASSWORD. Nunca se escriben en application.yml.
 */

@ConfigurationProperties(prefix = "atlas.bootstrap")
public record BootstrapProperties(String adminEmail, String adminPassword) {
}