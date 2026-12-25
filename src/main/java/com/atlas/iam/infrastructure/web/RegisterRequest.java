package com.atlas.iam.infrastructure.web;

// Importamos librerias
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/v1/auth/register. */
public record RegisterRequest(
        @NotBlank(message = "El correo electrónico es obligatorio.")
        @Email(message = "El correo electrónico no es válido.")
        @Size(max = 320, message = "El correo electrónico es demasiado largo.")
        String email,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 12, max = 128, message = "La contraseña debe tener entre 12 y 128 caracteres.")
        String password) {
}