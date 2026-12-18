package com.atlas.iam.application;

// Importamos librerias
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso: crear el primer usuario del sistema cuando aún no existe ninguno. */
@Service
public class BootstrapUserUseCase {

    // Mínimo de 12 caracteres, como recomienda OWASP ASVS
    static final int MIN_PASSWORD_LENGTH = 12;
    // Mismo tope que el login: evita saturar el hash Argon2
    static final int MAX_PASSWORD_LENGTH = 128;

    private final UserRepository users;
    private final PasswordHasher hasher;

    public BootstrapUserUseCase(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public boolean hasUsers() {
        return users.hasAny();
    }

    /**
     * Crea el usuario solo si no existe ninguno. Devuelve true si lo creó.
     * Lanza IllegalArgumentException si el correo o la contraseña no son válidos.
     */

    @Transactional
    public boolean createInitialUserIfNone(String email, String password) {
        if (users.hasAny()) {
            return false;
        }
        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH
                || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La contraseña inicial debe tener entre "
                    + MIN_PASSWORD_LENGTH + " y " + MAX_PASSWORD_LENGTH + " caracteres");
        }
        // User.register valida y normaliza el correo
        users.save(User.register(email, hasher.hash(password)));
        return true;
    }
}