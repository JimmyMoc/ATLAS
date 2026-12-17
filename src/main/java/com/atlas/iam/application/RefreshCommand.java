package com.atlas.iam.application;

/** Lo que necesita renovar la sesión: el refresh token y datos del cliente. */
public record RefreshCommand(String refreshToken, String ipAddress, String userAgent) {
}