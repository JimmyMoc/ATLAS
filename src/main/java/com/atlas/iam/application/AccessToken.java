package com.atlas.iam.application;

// Importamos librerias
import java.time.Instant;

/** Un access token ya emitido: el texto firmado y cuándo expira. */
public record AccessToken(String value, Instant expiresAt) {
}