package com.atlas.iam.infrastructure.web;

// Importamos librerias
import com.atlas.iam.application.InvalidCredentialsException;
import com.atlas.iam.application.InvalidRefreshTokenException;
import com.atlas.shared.web.Problems;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.atlas.iam.application.EmailAlreadyRegisteredException;
import com.atlas.iam.application.InvalidRegistrationException;

/**
 * Traduce los errores de autenticación y autorización a respuestas HTTP.
 * Va ANTES que el manejador global (precedencia más alta): si no, el
 * «cualquier excepción» del global los convertiría en un 500.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthExceptionHandler {

    private final RefreshCookies cookies;

    AuthExceptionHandler(RefreshCookies cookies) {
        this.cookies = cookies;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ProblemDetail> invalidCredentials(InvalidCredentialsException ex) {
        // Mensaje único: no revela si falló el correo, la contraseña o el estado de la cuenta
        return unauthorized("Credenciales inválidas",
                "No se pudo iniciar sesión con las credenciales proporcionadas.");
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ResponseEntity<ProblemDetail> invalidRefreshToken(InvalidRefreshTokenException ex) {
        ProblemDetail problem = Problems.of(HttpStatus.UNAUTHORIZED, "Sesión inválida",
                "El token de renovación no es válido o ya no está vigente.");
        // Se borra la cookie: no tiene sentido que el navegador siga enviándola
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .body(problem);
    }

    // Petición sin token, con token inválido o vencido
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> notAuthenticated(AuthenticationException ex) {
        return unauthorized("No autenticado", "Se requiere un token de acceso válido.");
    }

    // Autenticado pero sin permiso, o petición desde un origen no permitido
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> accessDenied(AccessDeniedException ex) {
        ProblemDetail problem = Problems.of(HttpStatus.FORBIDDEN, "Acceso denegado",
                "No tienes permiso para realizar esta acción.");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
    }

    // Registro con un correo que ya tiene cuenta. Mensaje genérico a propósito.
    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    ResponseEntity<ProblemDetail> emailAlreadyRegistered(EmailAlreadyRegisteredException ex) {
        ProblemDetail problem = Problems.of(HttpStatus.CONFLICT,
                "No se pudo crear la cuenta", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    // Datos de registro inválidos que pasaron la validación de la API
    @ExceptionHandler(InvalidRegistrationException.class)
    ResponseEntity<ProblemDetail> invalidRegistration(InvalidRegistrationException ex) {
        ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST,
                "Solicitud inválida", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    private ResponseEntity<ProblemDetail> unauthorized(String title, String detail) {
        ProblemDetail problem = Problems.of(HttpStatus.UNAUTHORIZED, title, detail);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem);
    }
}