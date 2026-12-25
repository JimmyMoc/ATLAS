package com.atlas.iam.application;

/** Reglas de contraseña para las cuentas nuevas. */
public final class PasswordPolicy {

    // Mínimo de 12 caracteres, como recomienda OWASP ASVS
    public static final int MIN_LENGTH = 12;
    // El máximo evita que contraseñas gigantes saturen el hash Argon2
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        return password != null
                && password.length() >= MIN_LENGTH
                && password.length() <= MAX_LENGTH;
    }
}