package com.atlas.iam.infrastructure.security;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;

import com.atlas.iam.application.GeneratedToken;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias del generador de refresh tokens. */
class Sha256RefreshTokenCodecTests {

    private final Sha256RefreshTokenCodec codec = new Sha256RefreshTokenCodec();

    @Test
    void generatedTokensAreDifferentAndLongEnough() {
        GeneratedToken first = codec.generate();
        GeneratedToken second = codec.generate();

        assertThat(first.value()).isNotEqualTo(second.value());
        // 256 bits en Base64 sin relleno = 43 caracteres
        assertThat(first.value()).hasSize(43);
    }

    @Test
    void storedHashIsSha256HexOfTheValueAndNotTheValueItself() {
        GeneratedToken token = codec.generate();

        assertThat(token.hash()).isEqualTo(codec.hash(token.value()));
        assertThat(token.hash()).matches("[0-9a-f]{64}");
        assertThat(token.hash()).isNotEqualTo(token.value());
    }

    @Test
    void hashIsDeterministicAndMatchesTheKnownSha256Vector() {
        // Vector de prueba estándar: SHA-256("abc")
        assertThat(codec.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}