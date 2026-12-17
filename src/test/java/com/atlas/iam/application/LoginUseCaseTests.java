package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas del login con repositorios falsos */
class LoginUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");
    private static final AuthPolicy POLICY =
            new AuthPolicy(3, Duration.ofMinutes(15), Duration.ofDays(30));
    private static final String PASSWORD = "Clave-Segura-123";

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryRefreshTokenRepository refreshTokens = new InMemoryRefreshTokenRepository();
    private final PasswordHasher hasher = new FakePasswordHasher();

    @BeforeEach
    void setUp() {
        users.save(User.register("ana@example.com", hasher.hash(PASSWORD)));
    }

    // Permite "viajar en el tiempo" creando el caso de uso con otro reloj
    private LoginUseCase useCaseAt(Instant instant) {
        return new LoginUseCase(users, refreshTokens, hasher, new FakeAccessTokenIssuer(),
                new FakeRefreshTokenCodec(), POLICY, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private LoginCommand command(String email, String password) {
        return new LoginCommand(email, password, "127.0.0.1", "JUnit");
    }

    @Test
    void successfulLoginReturnsTokensAndStoresOnlyTheRefreshHash() {
        LoginResult result = useCaseAt(NOW).login(command("ana@example.com", PASSWORD));

        assertThat(result.accessToken().value()).startsWith("jwt-");
        assertThat(result.refreshToken()).isEqualTo("raw-1");
        assertThat(result.refreshTokenExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));

        // En la base solo queda el hash, nunca el valor entregado al cliente
        assertThat(refreshTokens.all()).hasSize(1);
        assertThat(refreshTokens.all().get(0).tokenHash()).isEqualTo("hash-of-raw-1");
    }

    @Test
    void wrongPasswordIsRejectedAndCountsTheFailure() {
        assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(users.findByEmail("ana@example.com").orElseThrow().failedAttempts()).isEqualTo(1);
        assertThat(refreshTokens.all()).isEmpty();
    }

    @Test
    void unknownEmailGivesTheSameErrorAsAWrongPassword() {
        Throwable unknownEmail = org.assertj.core.api.Assertions.catchThrowable(
                () -> useCaseAt(NOW).login(command("nadie@example.com", PASSWORD)));
        Throwable wrongPassword = org.assertj.core.api.Assertions.catchThrowable(
                () -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")));

        // Mismo tipo y mismo mensaje: no se puede distinguir un caso del otro
        assertThat(unknownEmail).isInstanceOf(InvalidCredentialsException.class);
        assertThat(unknownEmail.getMessage()).isEqualTo(wrongPassword.getMessage());
        assertThat(refreshTokens.all()).isEmpty();
    }

    @Test
    void accountLocksAfterTheMaximumNumberOfFailures() {
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        // Con la contraseña CORRECTA, ya bloqueada, también se rechaza
        assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(refreshTokens.all()).isEmpty();
    }

    @Test
    void lockExpiresAfterTheConfiguredDuration() {
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        // 16 minutos después (el bloqueo dura 15) vuelve a poder entrar
        Instant later = NOW.plus(Duration.ofMinutes(16));
        LoginResult result = useCaseAt(later).login(command("ana@example.com", PASSWORD));

        assertThat(result.accessToken().value()).startsWith("jwt-");
    }

    @Test
    void successfulLoginClearsPreviousFailures() {
        assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", "incorrecta")))
                .isInstanceOf(InvalidCredentialsException.class);

        useCaseAt(NOW).login(command("ana@example.com", PASSWORD));

        assertThat(users.findByEmail("ana@example.com").orElseThrow().failedAttempts()).isZero();
    }

    @Test
    void disabledUserCannotLogInEvenWithTheRightPassword() {
        users.save(User.restore(UUID.randomUUID(), "baja@example.com", hasher.hash(PASSWORD),
                UserStatus.DISABLED, 0, null, null));

        assertThatThrownBy(() -> useCaseAt(NOW).login(command("baja@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(refreshTokens.all()).isEmpty();
    }

    @Test
    void missingCredentialsAreRejected() {
        assertThatThrownBy(() -> useCaseAt(NOW).login(command(null, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> useCaseAt(NOW).login(command("ana@example.com", null)))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // --- Versiones falsas de los contratos: rápidas y predecibles ---

    private static final class FakePasswordHasher implements PasswordHasher {
        @Override
        public String hash(String rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String storedHash) {
            return storedHash.equals("hashed:" + rawPassword);
        }
    }

    private static final class FakeAccessTokenIssuer implements AccessTokenIssuer {
        @Override
        public AccessToken issue(UUID userId, List<String> authenticationMethods) {
            return new AccessToken("jwt-" + userId, NOW.plus(Duration.ofMinutes(15)));
        }
    }

    private static final class FakeRefreshTokenCodec implements RefreshTokenCodec {
        private int counter;

        @Override
        public GeneratedToken generate() {
            counter++;
            String raw = "raw-" + counter;
            return new GeneratedToken(raw, hash(raw));
        }

        @Override
        public String hash(String rawToken) {
            return "hash-of-" + rawToken;
        }
    }
}