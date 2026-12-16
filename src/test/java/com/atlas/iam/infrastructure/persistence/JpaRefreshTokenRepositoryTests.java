package com.atlas.iam.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Prueba de integración contra PostgreSQL real. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaRefreshTokenRepositoryTests {

    @Autowired
    private RefreshTokenRepository tokens;

    @Autowired
    private UserRepository users;

    // refresh_token tiene una clave foránea a app_user: primero hace falta un usuario
    private User newUser() {
        return users.save(User.register("rt." + UUID.randomUUID() + "@example.com", "hash"));
    }

    // Hash único de 64 caracteres para no chocar con el índice único
    private String randomHash() {
        return (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "").substring(0, 64);
    }

    private RefreshToken issue(User user, UUID familyId, String hash) {
        return tokens.save(RefreshToken.issue(user.id(), familyId, hash,
                Instant.now(), Duration.ofDays(30), "127.0.0.1", "JUnit"));
    }

    @Test
    void savesAndFindsByHash() {
        User user = newUser();
        UUID family = UUID.randomUUID();
        String hash = randomHash();
        issue(user, family, hash);

        RefreshToken found = tokens.findByTokenHashForUpdate(hash).orElseThrow();

        assertThat(found.familyId()).isEqualTo(family);
        assertThat(found.userId()).isEqualTo(user.id());
        assertThat(found.isRevoked()).isFalse();
    }

    @Test
    void persistsRotation() {
        User user = newUser();
        UUID family = UUID.randomUUID();
        String firstHash = randomHash();
        RefreshToken first = issue(user, family, firstHash);
        // El sustituto debe existir antes de que el primero apunte a él (clave foránea)
        RefreshToken second = issue(user, family, randomHash());

        first.rotatedTo(second.id(), Instant.now());
        tokens.save(first);

        RefreshToken reloaded = tokens.findByTokenHashForUpdate(firstHash).orElseThrow();
        assertThat(reloaded.isRevoked()).isTrue();
        assertThat(reloaded.wasRotated()).isTrue();
        assertThat(reloaded.replacedBy()).isEqualTo(second.id());
    }

    @Test
    void revokeFamilyOnlyAffectsThatFamily() {
        User user = newUser();
        UUID familyA = UUID.randomUUID();
        UUID familyB = UUID.randomUUID();
        issue(user, familyA, randomHash());
        issue(user, familyA, randomHash());
        String otherHash = randomHash();
        issue(user, familyB, otherHash);

        int revoked = tokens.revokeFamily(familyA, Instant.now());

        assertThat(revoked).isEqualTo(2);
        // la otra familia (otra sesión) sigue vigente
        assertThat(tokens.findByTokenHashForUpdate(otherHash).orElseThrow().isRevoked()).isFalse();
    }

    @Test
    void revokeAllByUserClosesEverySession() {
        User user = newUser();
        String hashOne = randomHash();
        String hashTwo = randomHash();
        issue(user, UUID.randomUUID(), hashOne);
        issue(user, UUID.randomUUID(), hashTwo);

        int revoked = tokens.revokeAllByUser(user.id(), Instant.now());

        assertThat(revoked).isEqualTo(2);
        assertThat(tokens.findByTokenHashForUpdate(hashOne).orElseThrow().isRevoked()).isTrue();
        assertThat(tokens.findByTokenHashForUpdate(hashTwo).orElseThrow().isRevoked()).isTrue();
    }
}