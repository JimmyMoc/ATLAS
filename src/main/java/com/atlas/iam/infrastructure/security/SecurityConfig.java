package com.atlas.iam.infrastructure.security;

// Importamos librerias
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// Ultima agregada
import org.springframework.http.HttpMethod;

/**
 * Reglas de seguridad HTTP de ATLAS: API sin sesión, denegación por defecto
 * y validación de JWT en cada petición.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // habilita @PreAuthorize en los casos de uso y controladores
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            ProblemSecurityHandlers problemHandlers) throws Exception {
        http
                // Sin sesión: el servidor no recuerda al usuario entre peticiones
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // CSRF protege sesiones con cookies; aquí no hay sesión
                .csrf(csrf -> csrf.disable())

                // Sin mecanismos heredados: solo se acepta el token Bearer
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())

                .authorizeHttpRequests(auth -> auth
                        // Públicas: solo estas tres rutas y solo por POST. Todo lo demás,
                        // incluido /api/v1/auth/logout-all, exige un token válido.
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/logout").permitAll()
                        // Para saber si la aplicación está viva
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        // DENEGACIÓN POR DEFECTO: todo lo demás exige token válido
                        .anyRequest().authenticated())

                // Los 401 y 403 salen en formato Problem Details
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problemHandlers)
                        .accessDeniedHandler(problemHandlers))

                // Valida el JWT con el JwtDecoder que definimos en JwtConfig
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(problemHandlers)
                        .accessDeniedHandler(problemHandlers));

        return http.build();
    }
}