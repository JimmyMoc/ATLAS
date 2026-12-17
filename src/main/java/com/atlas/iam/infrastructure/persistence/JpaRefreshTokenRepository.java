package com.atlas.iam.infrastructure.persistence;

// Importamos liberias
import com.atlas.iam.domain.RefreshToken;
import com.atlas.iam.domain.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Adaptador: cumple el contrato RefreshTokenRepository usando JPA. */
@Repository
public class JpaRefreshTokenRepository implements RefreshTokenRepository {

    private final SpringDataRefreshTokenRepository jpa;

    public JpaRefreshTokenRepository(SpringDataRefreshTokenRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public RefreshToken save(RefreshToken token) {
        RefreshTokenJpaEntity entity = jpa.findById(token.id())
                .map(existing -> {
                    existing.updateFrom(token);
                    return existing;
                })
                .orElseGet(() -> RefreshTokenJpaEntity.from(token));
        return jpa.saveAndFlush(entity).toDomain();
    }

    // Si ya hay una transacción abierta (la del caso de uso), se une a ella y el
    // bloqueo dura hasta el final de la operación completa.
    @Override
    @Transactional
    public Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(RefreshTokenJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public int revokeFamily(UUID familyId, Instant now) {
        return jpa.revokeFamily(familyId, now);
    }

    @Override
    @Transactional
    public int revokeAllByUser(UUID userId, Instant now) {
        return jpa.revokeAllByUser(userId, now);
    }
}