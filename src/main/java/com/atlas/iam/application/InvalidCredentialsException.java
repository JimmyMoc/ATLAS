package com.atlas.iam.application;

/**
 * Se lanza ante CUALQUIER fallo de login: correo inexistente, contraseña
 * incorrecta, cuenta desactivada o bloqueada.
 */

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciales inválidas");
    }
}