package com.atlas.iam.infrastructure.persistence;

//Importamos librerías
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adaptador: cumple el contrato UserRepository del dominio usando JPA.
 * Su trabajo es traducir entre el User del dominio y UserJpaEntity.
 */

@Repository
public class JpaUserRepository implements UserRepository {

    private final SpringDataUserRepository jpa;

    // Spring inyecta aquí la implementación generada automáticamente
    public JpaUserRepository(SpringDataUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findById(UUID id) {
        // findById devuelve la entidad; .map la convierte a User del dominio
        return jpa.findById(id).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpa.findByEmailIgnoreCase(email).map(UserJpaEntity::toDomain);
    }

    @Override
    public User save(User user) {

        // 1) Si el usuario ya existe en la base, se carga y se le copian los cambios (así se conservan datos como created_at).
        // 2) Si no existe, se crea una entidad nueva.

        UserJpaEntity entity = jpa.findById(user.id())
                .map(existing -> {
                    existing.updateFrom(user);
                    return existing;
                })
                .orElseGet(() -> UserJpaEntity.from(user));

        // saveAndFlush escribe en la base en este momento (no espera al final),
        // de modo que la versión que devolvemos ya es la real.

        return jpa.saveAndFlush(entity).toDomain();
    }

    @Override
    public boolean hasAny() {
        return jpa.count() > 0;
    }
}