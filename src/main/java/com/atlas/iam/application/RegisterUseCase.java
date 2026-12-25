package com.atlas.iam.application;

// Importamos librerias.
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: crear una cuenta nueva y abrir su primera sesión. La cuenta nace
 * activa y sin ningún permiso. Todavía no se verifica el correo (ver ADR-0005).
 */
@Service
public class RegisterUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final LoginUseCase loginUseCase;

    public RegisterUseCase(UserRepository users, PasswordHasher hasher, LoginUseCase loginUseCase) {
        this.users = users;
        this.hasher = hasher;
        this.loginUseCase = loginUseCase;
    }

    @Transactional
    public LoginResult register(RegisterCommand command) {
        if (command.email() == null || command.password() == null) {
            throw new InvalidRegistrationException("Debes indicar correo y contraseña.");
        }
        if (!PasswordPolicy.isValid(command.password())) {
            throw new InvalidRegistrationException("La contraseña debe tener entre "
                    + PasswordPolicy.MIN_LENGTH + " y " + PasswordPolicy.MAX_LENGTH + " caracteres.");
        }

        // El hash se calcula SIEMPRE, antes de mirar si el correo existe: así un
        // correo repetido tarda lo mismo que uno nuevo y el tiempo no lo delata.
        String passwordHash = hasher.hash(command.password());

        User user;
        try {
            // User.register valida y normaliza el correo
            user = User.register(command.email(), passwordHash);
        } catch (IllegalArgumentException e) {
            throw new InvalidRegistrationException("El correo electrónico no es válido.");
        }

        if (users.findByEmail(user.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }
        try {
            users.save(user);
        } catch (DataIntegrityViolationException e) {
            // Dos registros simultáneos con el mismo correo: el índice único dejó pasar solo uno
            throw new EmailAlreadyRegisteredException();
        }

        // La sesión nueva es idéntica a la de un inicio de sesión normal
        return loginUseCase.login(new LoginCommand(
                user.email(), command.password(), command.ipAddress(), command.userAgent()));
    }
}