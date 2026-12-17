package com.atlas.iam.application;

// Importar librerias
import com.atlas.iam.domain.RefreshTokenRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso: cerrar sesión (RF-005). */
@Service
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokens;
    private final RefreshTokenCodec refreshCodec;
    private final Clock clock;

    public LogoutUseCase(RefreshTokenRepository refreshTokens, RefreshTokenCodec refreshCodec, Clock clock) {
        this.refreshTokens = refreshTokens;
        this.refreshCodec = refreshCodec;
        this.clock = clock;
    }

    /**
     * Cierra la sesión a la que pertenece el refresh token. Nunca falla: con un
     * token vacío, desconocido o ya revocado no hace nada, para no dar pistas.
     */
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHashForUpdate(refreshCodec.hash(refreshToken))
                // Se revoca la familia completa: es la sesión entera, no un solo eslabón
                .ifPresent(token -> refreshTokens.revokeFamily(token.familyId(), clock.instant()));
    }

    /** Cierra todas las sesiones del usuario (por ejemplo, tras sospechar de un robo). */
    @Transactional
    public void logoutAll(UUID userId) {
        refreshTokens.revokeAllByUser(userId, clock.instant());
    }
}