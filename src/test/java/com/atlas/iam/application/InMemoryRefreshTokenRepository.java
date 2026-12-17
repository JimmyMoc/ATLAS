package com.atlas.iam.application;

// Importamos librerias
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositorio falso para pruebas: guarda los refresh tokens en un mapa. */
class InMemoryRefreshTokenRepository implements RefreshTokenRepository {

    private final Map<UUID, RefreshToken> store = new HashMap<>();

    @Override
    public RefreshToken save(RefreshToken token) {
        store.put(token.id(), token);
        return token;
    }

    @Override
    public Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash) {
        return store.values().stream()
                .filter(token -> token.tokenHash().equals(tokenHash))
                .findFirst();
    }

    @Override
    public int revokeFamily(UUID familyId, Instant now) {
        return revokeWhere(token -> token.familyId().equals(familyId), now);
    }

    @Override
    public int revokeAllByUser(UUID userId, Instant now) {
        return revokeWhere(token -> token.userId().equals(userId), now);
    }

    private int revokeWhere(java.util.function.Predicate<RefreshToken> filter, Instant now) {
        int revoked = 0;
        for (RefreshToken token : store.values()) {
            if (filter.test(token) && !token.isRevoked()) {
                token.revoke(now);
                revoked++;
            }
        }
        return revoked;
    }

    /** Ayuda para las pruebas: todos los tokens guardados. */
    List<RefreshToken> all() {
        return new ArrayList<>(store.values());
    }
}