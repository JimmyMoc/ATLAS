package com.atlas.iam.application;

/** Lo que necesita el login: credenciales y datos del cliente (para la sesión). */

public record LoginCommand(String email, String password, String ipAddress, String userAgent) {
}