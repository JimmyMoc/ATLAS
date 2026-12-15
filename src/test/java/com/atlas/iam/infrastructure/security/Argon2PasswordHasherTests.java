package com.atlas.iam.infrastructure.security;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

/** Prueba unitaria*/
class Argon2PasswordHasherTests {

    private final Argon2PasswordHasher hasher = new Argon2PasswordHasher();

    @Test
    void hashIsNotThePlainPasswordAndUsesArgon2id() {
        String hash = hasher.hash("Clave-Segura-123");

        // el hash nunca debe contener la contraseña original
        assertThat(hash).doesNotContain("Clave-Segura-123");
        assertThat(hash).startsWith("$argon2id$");

        // debe caber en la columna password_hash (255 caracteres)
        assertThat(hash.length()).isLessThan(255);
    }

    @Test
    void matchesOnlyTheCorrectPassword() {
        String hash = hasher.hash("Clave-Segura-123");

        assertThat(hasher.matches("Clave-Segura-123", hash)).isTrue();

        // mayúsculas y minúsculas cuentan
        assertThat(hasher.matches("clave-segura-123", hash)).isFalse();
        assertThat(hasher.matches("otra", hash)).isFalse();
    }

    @Test
    void samePasswordProducesDifferentHashesBecauseOfSalt() {
        String first = hasher.hash("Clave-Segura-123");
        String second = hasher.hash("Clave-Segura-123");

        // la sal aleatoria hace que cada hash sea distinto...
        assertThat(first).isNotEqualTo(second);

        // ...pero ambos verifican contra la misma contraseña
        assertThat(hasher.matches("Clave-Segura-123", first)).isTrue();
        assertThat(hasher.matches("Clave-Segura-123", second)).isTrue();
    }
}