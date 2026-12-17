package com.atlas.iam.infrastructure.security;

// Importamos librerias
import com.atlas.iam.application.GeneratedToken;
import com.atlas.iam.application.RefreshTokenCodec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Genera refresh tokens de 256 bits aleatorios y los hashea con SHA-256.
 * SHA-256 basta (y es lo adecuado) porque el token ya es imposible de adivinar:
 * no necesita un hash lento como las contraseñas, y al ser determinista permite
 * buscar el token por su hash.
 */

@Component
public class Sha256RefreshTokenCodec implements RefreshTokenCodec {

    private static final int TOKEN_BYTES = 32; // 32 bytes = 256 bits

    // SecureRandom usa una fuente criptográficamente segura (no usar Random)
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public GeneratedToken generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        // Base64 apto para URL y sin relleno: 43 caracteres, seguros para encabezados
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new GeneratedToken(value, hash(value));
    }

    @Override
    public String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            // Hexadecimal: siempre 64 caracteres, como la columna token_hash
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}