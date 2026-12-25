package com.atlas.iam.application;

/**
 * El correo ya tiene cuenta. El mensaje es genérico a propósito: no repite el
 * correo ni dice qué falló exactamente.
 */

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("No se pudo crear la cuenta con los datos proporcionados.");
    }
}