package com.atlas.iam.infrastructure.web;

// Importamos librerias
import com.atlas.iam.application.LoginCommand;
import com.atlas.iam.application.LoginResult;
import com.atlas.iam.application.LoginUseCase;
import com.atlas.iam.application.LogoutUseCase;
import com.atlas.iam.application.RefreshCommand;
import com.atlas.iam.application.RefreshUseCase;
import com.atlas.iam.application.RegisterCommand;
import com.atlas.iam.application.RegisterUseCase;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de autenticación. Solo traduce HTTP a los casos de uso y viceversa.
 * El refresh token viaja en una cookie HttpOnly; el access token, en el cuerpo.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RegisterUseCase registerUseCase;
    private final RefreshUseCase refreshUseCase;
    private final LogoutUseCase logoutUseCase;
    private final RefreshCookies cookies;
    private final OriginGuard originGuard;

    public AuthController(LoginUseCase loginUseCase, RegisterUseCase registerUseCase,
                          RefreshUseCase refreshUseCase, LogoutUseCase logoutUseCase,
                          RefreshCookies cookies, OriginGuard originGuard) {
        this.loginUseCase = loginUseCase;
        this.registerUseCase = registerUseCase;
        this.refreshUseCase = refreshUseCase;
        this.logoutUseCase = logoutUseCase;
        this.cookies = cookies;
        this.originGuard = originGuard;
    }

    // Crea la cuenta y abre la primera sesión: la respuesta es igual a la del login
    @PostMapping("/register")
    ResponseEntity<TokenResponse> register(@Valid @RequestBody RegisterRequest body,
                                           HttpServletRequest request) {
        originGuard.check(request);
        LoginResult result = registerUseCase.register(new RegisterCommand(
                body.email(), body.password(), clientIp(request), userAgent(request)));
        return tokens(result, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest body,
                                        HttpServletRequest request) {
        originGuard.check(request);
        LoginResult result = loginUseCase.login(new LoginCommand(
                body.email(), body.password(), clientIp(request), userAgent(request)));
        return tokens(result, HttpStatus.OK);
    }

    @PostMapping("/refresh")
    ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        // Antes de tocar el token: una petición de un origen ajeno no debe poder gastarlo
        originGuard.check(request);
        LoginResult result = refreshUseCase.refresh(new RefreshCommand(
                refreshToken, clientIp(request), userAgent(request)));
        return tokens(result, HttpStatus.OK);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        originGuard.check(request);
        logoutUseCase.logout(refreshToken);
        return noContentClearingCookie();
    }

    // El usuario sale del JWT ya validado (sub), nunca de la petición
    @PostMapping("/logout-all")
    ResponseEntity<Void> logoutAll(@AuthenticationPrincipal Jwt jwt) {
        logoutUseCase.logoutAll(UUID.fromString(jwt.getSubject()));
        return noContentClearingCookie();
    }

    // no-store: ningún navegador ni proxy debe guardar una respuesta con tokens
    private ResponseEntity<TokenResponse> tokens(LoginResult result, HttpStatus status) {
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,
                        cookies.issue(result.refreshToken(), result.refreshTokenExpiresAt()).toString())
                .body(TokenResponse.from(result));
    }

    private ResponseEntity<Void> noContentClearingCookie() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .build();
    }

    // IP de la conexión directa; X-Forwarded-For se puede falsificar
    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private String userAgent(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }
}