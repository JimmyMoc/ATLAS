package com.atlas.iam.infrastructure.bootstrap;

// Importamos librerias
import com.atlas.iam.application.BootstrapUserUseCase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Se ejecuta una vez al arrancar la aplicación y crea el usuario inicial si
 * corresponde. Si la configuración es inválida, la excepción detiene el arranque:
 * es mejor fallar que crear una cuenta débil en silencio.
 */

@Component
@EnableConfigurationProperties(BootstrapProperties.class)
class InitialUserRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialUserRunner.class);

    private final BootstrapProperties properties;
    private final BootstrapUserUseCase useCase;

    InitialUserRunner(BootstrapProperties properties, BootstrapUserUseCase useCase) {
        this.properties = properties;
        this.useCase = useCase;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = properties.adminEmail();
        String password = properties.adminPassword();
        boolean configured = email != null && !email.isBlank()
                && password != null && !password.isBlank();

        if (!configured) {
            if (!useCase.hasUsers()) {
                log.warn("No existen usuarios y no hay usuario inicial configurado. Define "
                        + "ATLAS_BOOTSTRAP_ADMIN_EMAIL y ATLAS_BOOTSTRAP_ADMIN_PASSWORD para crear el primero.");
            }
            return;
        }

        try {
            if (useCase.createInitialUserIfNone(email, password)) {
                // No se escribe ni la contraseña ni el correo en el log
                log.info("Usuario inicial creado.");
            }
        } catch (DataIntegrityViolationException e) {
            // Otra instancia arrancó a la vez y lo creó primero: el índice único lo impidió
            log.info("El usuario inicial ya fue creado por otra instancia.");
        }
    }
}