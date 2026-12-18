package com.atlas.iam.infrastructure.web;

// Importamos librerias
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/v1/auth/refresh y /api/v1/auth/logout. */
public record RefreshRequest(@NotBlank @Size(max = 256) String refreshToken) {
}