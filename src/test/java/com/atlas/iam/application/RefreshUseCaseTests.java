package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas de la renovación de sesión con repositorios falsos. */
class RefreshUseCaseTests {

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
    }

    private LoginUseCase loginAt(Instant instant) {
        return new LoginUseCase(users, refreshTokens, hasher, new FakeAccessTokenIssuer(),
                codec, POLICY, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private RefreshUseCase refreshAt(Instant instant) {
        return new RefreshUseCase(users, refreshTokens, new FakeAccessTokenIssuer(),
                codec, POLICY, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private String loginAndGetRefreshToken() {
        return loginAt(NOW)
                .login(new LoginCommand("ana@example.com", PASSWORD, "127.0.0.1", "JUnit"))
                .refreshToken();
    }

    private RefreshCommand command(String token) {
        return new RefreshCommand(token, "127.0.0.1", "JUnit");
    }

    private RefreshToken tokenByHash(String hash) {
        return refreshTokens.findByTokenHashForUpdate(hash).orElseThrow();
    }

    @Test
    void refreshRotatesTheTokenWithinTheSameFamily() {
        String first = loginAndGetRefreshToken(); // raw-1

        LoginResult result = refreshAt(NOW.plusSeconds(60)).refresh(command(first));

        assertThat(result.refreshToken()).isEqualTo("raw-2");
        assertThat(refreshTokens.all()).hasSize(2);

        RefreshToken old = tokenByHash("hash-of-raw-1");
        RefreshToken fresh = tokenByHash("hash-of-raw-2");
        assertThat(old.isRevoked()).isTrue();
        assertThat(old.replacedBy()).isEqualTo(fresh.id());
        assertThat(fresh.isRevoked()).isFalse();
        assertThat(fresh.familyId()).isEqualTo(old.familyId());
    }

    @Test
    void reusingARotatedTokenRevokesTheWholeFamily() {
        String first = loginAndGetRefreshToken();
        String second = refreshAt(NOW.plusSeconds(60)).refresh(command(first)).refreshToken();

        // Alguien presenta de nuevo el primero, que ya fue canjeado
        assertThatThrownBy(() -> refreshAt(NOW.plusSeconds(120)).refresh(command(first)))
                .isInstanceOf(InvalidRefreshTokenException.class);

        // Toda la familia queda revocada, incluido el token legítimo más nuevo
        assertThat(refreshTokens.all()).allMatch(RefreshToken::isRevoked);
        assertThatThrownBy(() -> refreshAt(NOW.plusSeconds(180)).refresh(command(second)))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void unknownTokenIsRejected() {
        assertThatThrownBy(() -> refreshAt(NOW).refresh(command("no-existe")))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void missingTokenIsRejected() {
        assertThatThrownBy(() -> refreshAt(NOW).refresh(command(null)))
                .isInstanceOf(InvalidRefreshTokenException.class);
        assertThatThrownBy(() -> refreshAt(NOW).refresh(command("   ")))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void expiredTokenIsRejectedAndNothingNewIsIssued() {
        String first = loginAndGetRefreshToken();

        // El refresh token dura 30 días: a los 31 ya no sirve
        assertThatThrownBy(() -> refreshAt(NOW.plus(Duration.ofDays(31))).refresh(command(first)))
                .isInstanceOf(InvalidRefreshTokenException.class);
        assertThat(refreshTokens.all()).hasSize(1);
    }

    @Test
    void revokedTokenIsRejectedAfterALogout() {
        String first = loginAndGetRefreshToken();
        User user = users.findByEmail("ana@example.com").orElseThrow();
        refreshTokens.revokeAllByUser(user.id(), NOW);

        assertThatThrownBy(() -> refreshAt(NOW.plusSeconds(60)).refresh(command(first)))
                .isInstanceOf(InvalidRefreshTokenException.class);
        assertThat(refreshTokens.all()).hasSize(1);
    }

    @Test
    void disabledUserLosesTheSession() {
        String first = loginAndGetRefreshToken();
        User user = users.findByEmail("ana@example.com").orElseThrow();
        users.save(User.restore(user.id(), user.email(), user.passwordHash(),
                UserStatus.DISABLED, 0, null, null));

        assertThatThrownBy(() -> refreshAt(NOW.plusSeconds(60)).refresh(command(first)))
                .isInstanceOf(InvalidRefreshTokenException.class);
        assertThat(refreshTokens.all()).allMatch(RefreshToken::isRevoked);
    }

    @Test
    void temporaryLockDoesNotBlockRenewingAnOpenSession() {
        String first = loginAndGetRefreshToken();
        User user = users.findByEmail("ana@example.com").orElseThrow();
        // Alguien falla la contraseña a propósito hasta bloquear la cuenta
        user.registerFailedLogin(NOW, 1, Duration.ofMinutes(15));
        users.save(user);
        assertThat(user.isLocked(NOW)).isTrue();

        // La sesión ya abierta debe poder renovarse igualmente
        LoginResult result = refreshAt(NOW.plusSeconds(60)).refresh(command(first));

        assertThat(result.refreshToken()).isEqualTo("raw-2");
    }
}