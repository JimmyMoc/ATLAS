package com.atlas.iam.application;

/**
 * Contrato para proteger contraseñas. Los casos de uso dependen de esta
 * interfaz y no de un algoritmo concreto.
 */

public interface PasswordHasher {

    /** Convierte una contraseña en un hash seguro para guardar. */
    String hash(String rawPassword);

    /** Comprueba si una contraseña corresponde al hash guardado. */
    boolean matches(String rawPassword, String storedHash);
}
