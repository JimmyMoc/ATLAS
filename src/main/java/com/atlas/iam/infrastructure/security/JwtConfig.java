package com.atlas.iam.infrastructure.security;

// Importamos librerias
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Crea las piezas para firmar y validar JWT: el par de claves RSA, el
 * codificador (firma con la privada) y el decodificador (valida con la pública).
 */

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    /**
     * Genera un par de claves RSA al arrancar. SOLO PARA DESARROLLO Y PRUEBAS:
     * al reiniciar se pierden. En producción las claves vendrán de fuera del
     * repositorio (se hará en la fase de endurecimiento).
     */

    @Bean
    RSAKey jwtSigningKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            return new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                    .privateKey(pair.getPrivate())
                    // kid: identifica la clave; permitirá rotarlas sin romper todo
                    .keyID(UUID.randomUUID().toString())
                    .build();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA no disponible en esta JVM", e);
        }
    }

    /** Firma tokens con la clave privada. */
    @Bean
    JwtEncoder jwtEncoder(RSAKey signingKey) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(signingKey)));
    }

    /**
     * Valida tokens con la clave pública. Además de la firma y la expiración,
     * exige que el emisor y la audiencia sean los esperados.
     */

    @Bean
    JwtDecoder jwtDecoder(RSAKey signingKey, JwtProperties properties) {
        try {
            NimbusJwtDecoder decoder = NimbusJwtDecoder
                    .withPublicKey(signingKey.toRSAPublicKey())
                    .build();

            // Un token emitido para otro sistema no debe servir en el nuestro
            OAuth2TokenValidator<Jwt> audienceValidator = new JwtClaimValidator<List<String>>(
                    JwtClaimNames.AUD,
                    audience -> audience != null && audience.contains(properties.audience()));

            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(properties.issuer()), // expiración + emisor
                    audienceValidator));
            return decoder;
        } catch (JOSEException e) {
            throw new IllegalStateException("No se pudo obtener la clave pública", e);
        }
    }
}