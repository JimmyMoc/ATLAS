package com.atlas.iam.application;

// Importamos librerias
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso: iniciar sesión con correo y contraseña (RF-001, RF-002, RF-006). */
@Service
public class LoginUseCase {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordHasher hasher;
    private final AccessTokenIssuer accessTokens;
    private final RefreshTokenCodec refreshCodec;
    private final AuthPolicy policy;
    private final Clock clock;

    // Hash de una contraseña ficticia, calculado con el mismo algoritmo. Se usa
    // cuando el correo no existe, para que verificar tarde lo mismo que con un
    // usuario real (si no, el tiempo de respuesta delataría qué correos existen).

    private final String dummyHash;

    public LoginUseCase(UserRepository users, RefreshTokenRepository refreshTokens,
                        PasswordHasher hasher, AccessTokenIssuer accessTokens,
                        RefreshTokenCodec refreshCodec, AuthPolicy policy, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.hasher = hasher;
        this.accessTokens = accessTokens;
        this.refreshCodec = refreshCodec;
        this.policy = policy;
        this.clock = clock;
        this.dummyHash = hasher.hash("contraseña-ficticia-para-igualar-tiempos");
    }

    // noRollbackFor es CLAVE: por defecto Spring deshace lo guardado si se lanza
    // una excepción, y el intento fallido (y el bloqueo) se perderían.

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public LoginResult login(LoginCommand command) {
        if (command.email() == null || command.password() == null) {
            throw new InvalidCredentialsException();
        }

        Optional<User> found = users.findByEmail(command.email());

        // Siempre se verifica una contraseña, exista o no el usuario
        String hashToCheck = found.map(User::passwordHash).orElse(dummyHash);
        boolean passwordMatches = hasher.matches(command.password(), hashToCheck);

        if (found.isEmpty()) {
            throw new InvalidCredentialsException();
        }
        User user = found.get();
        Instant now = clock.instant();

        // Desactivado o bloqueado: se rechaza sin modificar su contador
        if (!user.canAuthenticate(now)) {
            throw new InvalidCredentialsException();
        }

        if (!passwordMatches) {
            user.registerFailedLogin(now, policy.maxFailedAttempts(), policy.lockDuration());
            users.save(user);
            throw new InvalidCredentialsException();
        }

        user.registerSuccessfulLogin();
        users.save(user);

        AccessToken accessToken = accessTokens.issue(user.id(), List.of("pwd"));

        // Un login nuevo abre una familia de refresh tokens nueva
        GeneratedToken refresh = refreshCodec.generate();
        RefreshToken stored = RefreshToken.issue(user.id(), UUID.randomUUID(), refresh.hash(),
                now, policy.refreshTokenTtl(), command.ipAddress(), command.userAgent());
        refreshTokens.save(stored);

        return new LoginResult(accessToken, refresh.value(), stored.expiresAt());
    }
}