package com.atlas.iam.domain;

//Importamos librerias
import java.util.Optional;
import java.util.UUID;

/** Puerto de salida: el dominio pide lo que necesita, sin saber cómo se guarda. */
public interface UserRepository {

    Optional<User> findById(UUID id);
    Optional<User> findByEmail(String email);
    User save(User user);

    /** ¿Existe al menos un usuario? Se usa para crear el primero. */
    boolean hasAny();
}