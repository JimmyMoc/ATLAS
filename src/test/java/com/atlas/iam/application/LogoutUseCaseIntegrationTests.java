package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Cierre de sesión completo contra PostgreSQL real. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LogoutUseCaseIntegrationTests {

    private static final String PASSWORD = "Clave-Segura-123";

    @Autowired
    private LoginUseCase login;

    @Autowired
    private RefreshUseCase refresh;

    @Autowired
    private LogoutUseCase logout;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordHasher hasher;

    private String newUserEmail() {
        String email = "logout." + UUID.randomUUID() + "@example.com";
        users.save(User.register(email, hasher.hash(PASSWORD)));
        return email;
    }

    private LoginResult loginAs(String email) {
        return login.login(new LoginCommand(email, PASSWORD, "127.0.0.1", "JUnit"));
    }

    private RefreshCommand command(String token) {
        return new RefreshCommand(token, "127.0.0.1", "JUnit");
    }

    @Test
    void afterLogoutTheRefreshTokenNoLongerWorks() {
        LoginResult session = loginAs(newUserEmail());

        logout.logout(session.refreshToken());

        assertThatThrownBy(() -> refresh.refresh(command(session.refreshToken())))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void logoutAllClosesEverySessionOfTheUser() {
        String email = newUserEmail();
        LoginResult sessionA = loginAs(email);
        LoginResult sessionB = loginAs(email);
        User user = users.findByEmail(email).orElseThrow();

        logout.logoutAll(user.id());

        assertThatThrownBy(() -> refresh.refresh(command(sessionA.refreshToken())))
                .isInstanceOf(InvalidRefreshTokenException.class);
        assertThatThrownBy(() -> refresh.refresh(command(sessionB.refreshToken())))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }
}