package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Renovación completa contra PostgreSQL real, con las implementaciones verdaderas. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RefreshUseCaseIntegrationTests {

    private static final String PASSWORD = "Clave-Segura-123";

    @Autowired
    private LoginUseCase login;

    @Autowired
    private RefreshUseCase refresh;

    @Autowired
    private UserRepository users;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private PasswordHasher hasher;

    @Autowired
    private RefreshTokenCodec codec;

    private LoginResult newSession() {
        String email = "refresh." + UUID.randomUUID() + "@example.com";
        users.save(User.register(email, hasher.hash(PASSWORD)));
        return login.login(new LoginCommand(email, PASSWORD, "127.0.0.1", "JUnit"));
    }

    private RefreshCommand command(String token) {
        return new RefreshCommand(token, "127.0.0.1", "JUnit");
    }

    @Test
    void reuseRevokesTheFamilyAndTheRevocationSurvivesTheException() {
        LoginResult first = newSession();
        LoginResult second = refresh.refresh(command(first.refreshToken()));
        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());

        assertThatThrownBy(() -> refresh.refresh(command(first.refreshToken())))
                .isInstanceOf(InvalidRefreshTokenException.class);

        // Si faltara noRollbackFor, esta revocación se habría deshecho
        RefreshToken newest = refreshTokens
                .findByTokenHashForUpdate(codec.hash(second.refreshToken())).orElseThrow();
        assertThat(newest.isRevoked()).isTrue();
    }

    @Test
    void twoSimultaneousRefreshesWithTheSameTokenCannotBothSucceed() throws Exception {
        LoginResult session = newSession();
        RefreshCommand command = command(session.refreshToken());

        // Las dos peticiones arrancan a la vez gracias al "semáforo" start
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await();
            try {
                refresh.refresh(command);
                return true;
            } catch (InvalidRefreshTokenException e) {
                return false;
            }
        };
        Future<Boolean> first = pool.submit(attempt);
        Future<Boolean> second = pool.submit(attempt);
        start.countDown();

        int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        pool.shutdown();

        // El bloqueo de fila garantiza que solo una canjea el token
        assertThat(successes).isEqualTo(1);
    }
}