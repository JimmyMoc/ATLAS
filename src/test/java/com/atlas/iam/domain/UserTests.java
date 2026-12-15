package com.atlas.iam.domain;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

// Pruebas unitarias del dominio. No usan Spring ni Docker.

class UserTests {

    // Fecha fija para controlar el tiempo en las pruebas
    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
    private static final Duration LOCK = Duration.ofMinutes(15);

    @Test
    void registerNormalizesEmailAndStartsActive() {
        User user = User.register("  Ana@Example.COM ", "hash");

        // espacios y mayúsculas eliminados
        assertThat(user.email()).isEqualTo("ana@example.com");
        assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
        // aún no se guardó, así que no tiene versión
        assertThat(user.version()).isNull();
    }

    @Test
    void registerRejectsInvalidEmail() {
        // un correo sin arroba debe lanzar una excepción
        assertThatThrownBy(() -> User.register("sin-arroba", "hash"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void locksTemporarilyAfterMaxFailedAttempts() {
        User user = User.register("ana@example.com", "hash");

        // 5 intentos fallidos con máximo de 5 -> se bloquea
        for (int i = 0; i < 5; i++) {
            user.registerFailedLogin(NOW, 5, LOCK);
        }

        assertThat(user.isLocked(NOW)).isTrue();
        assertThat(user.canAuthenticate(NOW)).isFalse();

        // pasados 16 minutos (el bloqueo dura 15) vuelve a poder entrar
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(16)))).isFalse();
    }

    @Test
    void successfulLoginClearsFailuresAndLock() {
        User user = User.register("ana@example.com", "hash");
        user.registerFailedLogin(NOW, 5, LOCK);
        user.registerFailedLogin(NOW, 5, LOCK);

        user.registerSuccessfulLogin();

        assertThat(user.failedAttempts()).isZero();
        assertThat(user.isLocked(NOW)).isFalse();
    }
}