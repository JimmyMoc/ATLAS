package com.atlas.iam.application;

/**
 * Se lanza ante cualquier fallo al renovar: token desconocido, vencido, revocado
 * o reutilizado. Siempre el mismo mensaje, para no dar pistas a un atacante.
 */

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Refresh token inválido");
    }
}