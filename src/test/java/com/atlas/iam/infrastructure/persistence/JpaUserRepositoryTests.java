package com.atlas.iam.infrastructure.persistence;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Prueba de integración: arranca la aplicación completa contra un PostgreSQL
 * real en Docker. Verifica que el dominio, JPA y las tablas encajan entre sí.
 */

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaUserRepositoryTests {

    @Autowired
    private UserRepository users; // Spring inyecta JpaUserRepository

    @Test
    void savesAndFindsByEmailIgnoringCase() {
        // El UUID hace único el correo: las pruebas no chocan entre sí
        String email = "ana." + UUID.randomUUID() + "@example.com";

        User saved = users.save(User.register(email, "hash"));

        // Primera vez que se guarda: la versión empieza en 0
        assertThat(saved.version()).isEqualTo(0L);
        // Buscar en mayúsculas debe encontrarlo igualmente
        assertThat(users.findByEmail(email.toUpperCase())).isPresent();
        assertThat(users.findById(saved.id())).isPresent();
    }

    @Test
    void persistsLockoutState() {
        String email = "luis." + UUID.randomUUID() + "@example.com";
        Instant now = Instant.now();
        User user = users.save(User.register(email, "hash"));

        // Con máximo 1 intento, el primer fallo ya bloquea la cuenta
        user.registerFailedLogin(now, 1, Duration.ofMinutes(15));
        users.save(user);

        // Se vuelve a leer de la base: el bloqueo debe haberse guardado
        User reloaded = users.findByEmail(email).orElseThrow();
        assertThat(reloaded.isLocked(now)).isTrue();
    }
}