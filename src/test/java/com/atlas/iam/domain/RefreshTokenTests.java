package com.atlas.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias del refresh token. Sin Spring ni Docker. */
class RefreshTokenTests {

    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");
    private static final Duration TTL = Duration.ofDays(30);

    private RefreshToken newToken() {
        return RefreshToken.issue(UUID.randomUUID(), UUID.randomUUID(), "hash",
                NOW, TTL, "127.0.0.1", "JUnit");
    }

    @Test
    void issueSetsExpirationFromTtl() {
        RefreshToken token = newToken();

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(TTL));
        assertThat(token.isRevoked()).isFalse();
        assertThat(token.wasRotated()).isFalse();
        assertThat(token.isActive(NOW)).isTrue();
        assertThat(token.isActive(NOW.plus(Duration.ofDays(31)))).isFalse();
    }

    @Test
    void revokeIsIdempotentAndKeepsTheFirstDate() {
        RefreshToken token = newToken();

        token.revoke(NOW);
        token.revoke(NOW.plusSeconds(60));

        assertThat(token.revokedAt()).isEqualTo(NOW);
        assertThat(token.isActive(NOW)).isFalse();
    }

    @Test
    void rotatedToRevokesTheTokenAndLinksItsReplacement() {
        RefreshToken token = newToken();
        UUID replacement = UUID.randomUUID();

        token.rotatedTo(replacement, NOW);

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.wasRotated()).isTrue();
        assertThat(token.replacedBy()).isEqualTo(replacement);
    }

    @Test
    void clientDataIsTruncatedToTheColumnLimits() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), UUID.randomUUID(), "hash",
                NOW, TTL, "x".repeat(100), "y".repeat(500));

        assertThat(token.ipAddress()).hasSize(45);
        assertThat(token.userAgent()).hasSize(255);
    }
}
