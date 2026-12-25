package com.atlas.iam.application;

/** Lo que necesita el registro: credenciales y datos del cliente (para la sesión). */
public record RegisterCommand(String email, String password, String ipAddress, String userAgent) {
}