package com.atlas.iam.application;

// Importamos las librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas del cierre de sesión con repositorios falsos. */
class LogoutUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");
    private static final AuthPolicy POLICY =
            new AuthPolicy(3, Duration.ofMinutes(15), Duration.ofDays(30));
    private static final String PASSWORD = "Clave-Segura-123";

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryRefreshTokenRepository refreshTokens = new InMemoryRefreshTokenRepository();
    private final PasswordHasher hasher = new FakePasswordHasher();
    // Una sola instancia para que el contador siga: raw-1, raw-2, raw-3...
    private final FakeRefreshTokenCodec codec = new FakeRefreshTokenCodec();

    @BeforeEach
    void setUp() {
        users.save(User.register("ana@example.com", hasher.hash(PASSWORD)));
        users.save(User.register("bob@example.com", hasher.hash(PASSWORD)));
    }

    // Cada llamada abre una sesión nueva (una familia nueva) y devuelve su refresh token
    private String loginAs(String email) {
        return new LoginUseCase(users, refreshTokens, hasher, new FakeAccessTokenIssuer(),
                codec, POLICY, Clock.fixed(NOW, ZoneOffset.UTC))
                .login(new LoginCommand(email, PASSWORD, "127.0.0.1", "JUnit"))
                .refreshToken();
    }

    private RefreshUseCase refreshUseCase() {
        return new RefreshUseCase(users, refreshTokens, new FakeAccessTokenIssuer(), codec,
                POLICY, Clock.fixed(NOW.plusSeconds(60), ZoneOffset.UTC));
    }

    private LogoutUseCase logoutUseCase() {
        return new LogoutUseCase(refreshTokens, codec, Clock.fixed(NOW.plusSeconds(120), ZoneOffset.UTC));
    }

    private RefreshToken tokenByHash(String hash) {
        return refreshTokens.findByTokenHashForUpdate(hash).orElseThrow();
    }

    @Test
    void logoutRevokesTheWholeSessionAndItCannotBeRenewed() {
        String first = loginAs("ana@example.com");
        String second = refreshUseCase().refresh(new RefreshCommand(first, "127.0.0.1", "JUnit"))
                .refreshToken();

        logoutUseCase().logout(second);

        assertThat(refreshTokens.all()).allMatch(RefreshToken::isRevoked);
        assertThatThrownBy(() -> refreshUseCase().refresh(new RefreshCommand(second, "127.0.0.1", "JUnit")))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void logoutNeverFailsWithUnknownOrMissingTokens() {
        assertThatCode(() -> logoutUseCase().logout("no-existe")).doesNotThrowAnyException();
        assertThatCode(() -> logoutUseCase().logout(null)).doesNotThrowAnyException();
        assertThatCode(() -> logoutUseCase().logout("   ")).doesNotThrowAnyException();
    }

    @Test
    void logoutOnlyClosesThatSession() {
        String first = loginAs("ana@example.com");  // sesión A
        loginAs("ana@example.com");                 // sesión B del mismo usuario

        logoutUseCase().logout(first);

        assertThat(tokenByHash("hash-of-raw-1").isRevoked()).isTrue();
        assertThat(tokenByHash("hash-of-raw-2").isRevoked()).isFalse();
    }

    @Test
    void logoutAllClosesEverySessionOfTheUser() {
        loginAs("ana@example.com");
        loginAs("ana@example.com");
        User ana = users.findByEmail("ana@example.com").orElseThrow();

        logoutUseCase().logoutAll(ana.id());

        assertThat(refreshTokens.all()).allMatch(RefreshToken::isRevoked);
    }

    @Test
    void logoutAllDoesNotAffectOtherUsers() {
        loginAs("ana@example.com");  // raw-1
        loginAs("bob@example.com");  // raw-2
        User ana = users.findByEmail("ana@example.com").orElseThrow();

        logoutUseCase().logoutAll(ana.id());

        assertThat(tokenByHash("hash-of-raw-1").isRevoked()).isTrue();
        assertThat(tokenByHash("hash-of-raw-2").isRevoked()).isFalse();
    }
}