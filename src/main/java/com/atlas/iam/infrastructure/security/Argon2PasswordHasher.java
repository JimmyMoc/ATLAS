package com.atlas.iam.infrastructure.security;

// Importamos librerias
import com.atlas.iam.application.PasswordHasher;
import java.util.Objects;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Implementación del contrato PasswordHasher con Argon2id.
 * Usa el codificador de Spring Security (que se apoya en Bouncy Castle).
 */

@Component
public class Argon2PasswordHasher implements PasswordHasher {

    // Parámetros, en este orden:
    //   16    -> bytes de sal aleatoria por contraseña
    //   32    -> bytes del hash resultante
    //   1     -> paralelismo (hilos)
    //   19456 -> memoria en KiB (19 MiB)
    //   2     -> iteraciones
    // Son los valores mínimos que recomienda OWASP para Argon2id.

    private final Argon2PasswordEncoder encoder =
            new Argon2PasswordEncoder(16, 32, 1, 19456, 2);

    @Override
    public String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword");

        // El resultado incluye algoritmo, parámetros, sal y hash en un solo texto
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String storedHash) {
        Objects.requireNonNull(rawPassword, "rawPassword");
        Objects.requireNonNull(storedHash, "storedHash");

        // Lee los parámetros y la sal del propio hash guardado
        return encoder.matches(rawPassword, storedHash);
    }
}