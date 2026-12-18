package com.atlas.iam.infrastructure.web;

// Importamos librerias
import com.atlas.iam.application.LoginCommand;
import com.atlas.iam.application.LoginResult;
import com.atlas.iam.application.LoginUseCase;
import com.atlas.iam.application.LogoutUseCase;
import com.atlas.iam.application.RefreshCommand;
import com.atlas.iam.application.RefreshUseCase;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de autenticación. Solo traduce HTTP a los casos de uso y viceversa:
 * no contiene reglas de negocio. Los errores (401, 400...) los convierten en
 * Problem Details los manejadores de excepciones.
 */

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RefreshUseCase refreshUseCase;
    private final LogoutUseCase logoutUseCase;

    public AuthController(LoginUseCase loginUseCase, RefreshUseCase refreshUseCase,
                          LogoutUseCase logoutUseCase) {
        this.loginUseCase = loginUseCase;
        this.refreshUseCase = refreshUseCase;
        this.logoutUseCase = logoutUseCase;
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest body,
                                        HttpServletRequest request) {
        LoginResult result = loginUseCase.login(new LoginCommand(
                body.email(), body.password(), clientIp(request), userAgent(request)));
        return tokens(result);
    }

    @PostMapping("/refresh")
    ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest body,
                                          HttpServletRequest request) {
        LoginResult result = refreshUseCase.refresh(new RefreshCommand(
                body.refreshToken(), clientIp(request), userAgent(request)));
        return tokens(result);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest body) {
        logoutUseCase.logout(body.refreshToken());
        return ResponseEntity.noContent().build();
    }

    // El usuario sale del JWT ya validado (sub), nunca del cuerpo de la petición:
    // así nadie puede cerrar las sesiones de otra persona enviando su id.
    @PostMapping("/logout-all")
    ResponseEntity<Void> logoutAll(@AuthenticationPrincipal Jwt jwt) {
        logoutUseCase.logoutAll(UUID.fromString(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    // no-store: ningún navegador ni proxy debe guardar una respuesta con tokens
    private ResponseEntity<TokenResponse> tokens(LoginResult result) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(TokenResponse.from(result));
    }

    // Se usa la IP de la conexión directa. X-Forwarded-For se puede falsificar:
    // cuando haya un proxy delante se configurará de forma explícita.
    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private String userAgent(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }
}