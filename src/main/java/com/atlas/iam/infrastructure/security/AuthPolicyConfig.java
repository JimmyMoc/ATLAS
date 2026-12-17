package com.atlas.iam.infrastructure.security;

// Importamos librerias
import com.atlas.iam.application.AuthPolicy;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Convierte los valores de atlas.security.auth en la política que usan los casos de uso. */
@Configuration
public class AuthPolicyConfig {

    @Bean
    AuthPolicy authPolicy(
            @Value("${atlas.security.auth.max-failed-attempts}") int maxFailedAttempts,
            @Value("${atlas.security.auth.lock-duration}") Duration lockDuration,
            @Value("${atlas.security.auth.refresh-token-ttl}") Duration refreshTokenTtl) {
        return new AuthPolicy(maxFailedAttempts, lockDuration, refreshTokenTtl);
    }
}