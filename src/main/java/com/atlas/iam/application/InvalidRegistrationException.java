package com.atlas.iam.application;

/**
 * Los datos de registro no son válidos (correo o contraseña). Los mensajes son
 * seguros para mostrarse al usuario: nunca incluyen lo que escribió.
 */

public class InvalidRegistrationException extends RuntimeException {

    public InvalidRegistrationException(String message) {
        super(message);
    }
}