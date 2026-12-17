package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.RefreshTokenRepository;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Login completo contra PostgreSQL real, con las implementaciones verdaderas. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LoginUseCaseIntegrationTests {

    private static final String PASSWORD = "Clave-Segura-123";

    @Autowired
    private LoginUseCase login;

    @Autowired
    private UserRepository users;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private PasswordHasher hasher;

    @Autowired
    private RefreshTokenCodec codec;

    private String newUserEmail() {
        String email = "login." + UUID.randomUUID() + "@example.com";
        users.save(User.register(email, hasher.hash(PASSWORD)));
        return email;
    }

    @Test
    void failedAttemptIsPersistedEvenThoughTheUseCaseThrows() {
        String email = newUserEmail();

        assertThatThrownBy(() -> login.login(new LoginCommand(email, "incorrecta", "127.0.0.1", "JUnit")))
                .isInstanceOf(InvalidCredentialsException.class);

        // Si faltara noRollbackFor, la transacción se desharía y esto sería 0
        assertThat(users.findByEmail(email).orElseThrow().failedAttempts()).isEqualTo(1);
    }

    @Test
    void successfulLoginIssuesARealJwtAndPersistsOnlyTheRefreshHash() {
        String email = newUserEmail();

        LoginResult result = login.login(new LoginCommand(email, PASSWORD, "127.0.0.1", "JUnit"));

        // Un JWT real tiene tres partes separadas por puntos
        assertThat(result.accessToken().value().split("\\.")).hasSize(3);
        // El refresh token se encuentra por su hash, no por su valor
        assertThat(refreshTokens.findByTokenHashForUpdate(codec.hash(result.refreshToken()))).isPresent();
        assertThat(refreshTokens.findByTokenHashForUpdate(result.refreshToken())).isEmpty();
    }
}