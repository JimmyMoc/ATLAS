package com.atlas.iam.application;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlas.iam.domain.User;
import org.junit.jupiter.api.Test;

/** Pruebas del primer usuario con repositorio falso. */
class BootstrapUserUseCaseTests {

    private static final String PASSWORD = "Contrasena-Inicial-123";

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final BootstrapUserUseCase useCase =
            new BootstrapUserUseCase(users, new FakePasswordHasher());

    @Test
    void createsTheFirstUserWithAHashedPasswordAndNormalizedEmail() {
        boolean created = useCase.createInitialUserIfNone("Admin@Example.COM", PASSWORD);

        assertThat(created).isTrue();
        User user = users.findByEmail("admin@example.com").orElseThrow();
        // Lo guardado es el hash, nunca la contraseña en claro
        assertThat(user.passwordHash()).isNotEqualTo(PASSWORD);
    }

    @Test
    void doesNothingWhenUsersAlreadyExist() {
        users.save(User.register("existente@example.com", "hash"));

        boolean created = useCase.createInitialUserIfNone("nuevo@example.com", PASSWORD);

        assertThat(created).isFalse();
        assertThat(users.findByEmail("nuevo@example.com")).isEmpty();
    }

    @Test
    void rejectsAShortPasswordAndCreatesNothing() {
        assertThatThrownBy(() -> useCase.createInitialUserIfNone("admin@example.com", "corta"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(users.hasAny()).isFalse();
    }

    @Test
    void rejectsAnInvalidEmailAndCreatesNothing() {
        assertThatThrownBy(() -> useCase.createInitialUserIfNone("sin-arroba", PASSWORD))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(users.hasAny()).isFalse();
    }
}