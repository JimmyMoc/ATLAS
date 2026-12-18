package com.atlas.iam.application;

// Importamos librerias
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositorio falso para pruebas: guarda los usuarios en un mapa. */
class InMemoryUserRepository implements UserRepository {

    private final Map<UUID, User> store = new HashMap<>();

    @Override
    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return store.values().stream()
                .filter(user -> user.email().equalsIgnoreCase(email))
                .findFirst();
    }

    @Override
    public User save(User user) {
        store.put(user.id(), user);
        return user;
    }

    @Override
    public boolean hasAny() {
        return !store.isEmpty();
    }
}