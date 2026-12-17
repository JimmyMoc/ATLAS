package com.atlas.iam.application;

/** Contrato para fabricar refresh tokens y calcular su hash. */
public interface RefreshTokenCodec {

    /** Genera un token aleatorio nuevo junto con su hash. */
    GeneratedToken generate();

    /** Calcula el hash de un token recibido del cliente, para buscarlo en la base. */
    String hash(String rawToken);
}
