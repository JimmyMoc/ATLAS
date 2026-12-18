package com.atlas.iam.infrastructure.web;

// Importamos librerias
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/v1/auth/login. */
public record LoginRequest(
        @NotBlank @Email @Size(max = 320) String email,
        // El máximo evita que contraseñas gigantes saturen el hash Argon2
        @NotBlank @Size(max = 128) String password) {
}