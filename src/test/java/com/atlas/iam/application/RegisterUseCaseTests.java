package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.domain.User;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

/** Pruebas del registro con repositorios falsos: sin Spring ni Docker. */
class RegisterUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-22T12:00:00Z");
    private static final AuthPolicy POLICY =
            new AuthPolicy(3, Duration.ofMinutes(15), Duration.ofDays(30));
    private static final String PASSWORD = "Clave-Segura-123";

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryRefreshTokenRepository refreshTokens = new InMemoryRefreshTokenRepository();
    private final PasswordHasher hasher = new FakePasswordHasher();

    private final LoginUseCase login = new LoginUseCase(users, refreshTokens, hasher,
            new FakeAccessTokenIssuer(), new FakeRefreshTokenCodec(), POLICY,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final RegisterUseCase register = new RegisterUseCase(users, hasher, login);

    private RegisterCommand command(String email, String password) {
        return new RegisterCommand(email, password, "127.0.0.1", "JUnit");
    }

    @Test
    void registerCreatesTheAccountAndStartsASession() {
        LoginResult result = register.register(command("Nueva@Example.COM", PASSWORD));

        assertThat(result.accessToken().value()).startsWith("jwt-");
        assertThat(result.refreshToken()).isEqualTo("raw-1");
        assertThat(refreshTokens.all()).hasSize(1);

        User user = users.findByEmail("nueva@example.com").orElseThrow();
        // Lo guardado es el hash, nunca la contraseña en claro
        assertThat(user.passwordHash()).isNotEqualTo(PASSWORD);
    }

    @Test
    void theNewAccountCanLogInAgainWithTheSamePassword() {
        register.register(command("nueva@example.com", PASSWORD));

        assertThatCode(() -> login.login(
                new LoginCommand("nueva@example.com", PASSWORD, "127.0.0.1", "JUnit")))
                .doesNotThrowAnyException();
    }

    @Test
    void anExistingEmailIsRejectedIgnoringCaseAndNoSecondSessionIsOpened() {
        register.register(command("nueva@example.com", PASSWORD));

        assertThatThrownBy(() -> register.register(command("NUEVA@example.com", PASSWORD)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);

        // Solo existe la sesión del primer registro
        assertThat(refreshTokens.all()).hasSize(1);
    }

    @Test
    void aShortPasswordIsRejectedAndNothingIsCreated() {
        assertThatThrownBy(() -> register.register(command("nueva@example.com", "corta")))
                .isInstanceOf(InvalidRegistrationException.class);

        assertThat(users.hasAny()).isFalse();
    }

    @Test
    void anInvalidEmailIsRejectedAndNothingIsCreated() {
        assertThatThrownBy(() -> register.register(command("sin-arroba", PASSWORD)))
                .isInstanceOf(InvalidRegistrationException.class);

        assertThat(users.hasAny()).isFalse();
    }

    @Test
    void missingDataIsRejected() {
        assertThatThrownBy(() -> register.register(command(null, PASSWORD)))
                .isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> register.register(command("nueva@example.com", null)))
                .isInstanceOf(InvalidRegistrationException.class);
    }
}