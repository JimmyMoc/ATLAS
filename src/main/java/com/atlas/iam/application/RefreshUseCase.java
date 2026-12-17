package com.atlas.iam.application;

// Importamos librerias
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import com.atlas.iam.domain.UserStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso: renovar la sesión rotando el refresh token (RF-003 y RF-004). */
@Service
public class RefreshUseCase {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AccessTokenIssuer accessTokens;
    private final RefreshTokenCodec refreshCodec;
    private final AuthPolicy policy;
    private final Clock clock;

    public RefreshUseCase(UserRepository users, RefreshTokenRepository refreshTokens,
                          AccessTokenIssuer accessTokens, RefreshTokenCodec refreshCodec,
                          AuthPolicy policy, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.accessTokens = accessTokens;
        this.refreshCodec = refreshCodec;
        this.policy = policy;
        this.clock = clock;
    }

    // noRollbackFor: la revocación de la familia debe guardarse aunque se lance
    // la excepción; si no, la detección de reutilización no serviría de nada.
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public LoginResult refresh(RefreshCommand command) {
        if (command.refreshToken() == null || command.refreshToken().isBlank()) {
            throw new InvalidRefreshTokenException();
        }

        // Se busca por el hash y se BLOQUEA la fila: dos peticiones simultáneas
        // con el mismo token no pueden canjearlo las dos.
        String hash = refreshCodec.hash(command.refreshToken());
        RefreshToken current = refreshTokens.findByTokenHashForUpdate(hash)
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = clock.instant();

        // REUTILIZACIÓN: este token ya se canjeó antes y alguien lo presenta otra
        // vez. Se asume robo: se cierra toda la familia de sesiones.
        if (current.wasRotated()) {
            refreshTokens.revokeFamily(current.familyId(), now);
            throw new InvalidRefreshTokenException();
        }

        // Revocado (por ejemplo, tras un logout) o vencido: simplemente no sirve
        if (!current.isActive(now)) {
            throw new InvalidRefreshTokenException();
        }

        // Solo exige cuenta ACTIVE: el bloqueo temporal por contraseñas fallidas
        // no debe poder usarse para expulsar a un usuario con sesión abierta.
        User user = users.findById(current.userId()).orElse(null);
        if (user == null || user.status() != UserStatus.ACTIVE) {
            refreshTokens.revokeFamily(current.familyId(), now);
            throw new InvalidRefreshTokenException();
        }

        // Rotación: el nuevo se guarda primero (el viejo apunta a él por clave
        // foránea) y después el viejo queda revocado y enlazado.
        GeneratedToken next = refreshCodec.generate();
        RefreshToken replacement = RefreshToken.issue(user.id(), current.familyId(), next.hash(),
                now, policy.refreshTokenTtl(), command.ipAddress(), command.userAgent());
        refreshTokens.save(replacement);
        current.rotatedTo(replacement.id(), now);
        refreshTokens.save(current);

        // De momento siempre "pwd"; con MFA se heredará el método de la familia
        AccessToken accessToken = accessTokens.issue(user.id(), List.of("pwd"));
        return new LoginResult(accessToken, next.value(), replacement.expiresAt());
    }
}