package com.atlas.iam.application;

/**
 * Un refresh token recién generado. "value" es lo único que recibe el cliente
 * y NO se guarda; "hash" es lo que se almacena en la base de datos.
 */

public record GeneratedToken(String value, String hash) {
}