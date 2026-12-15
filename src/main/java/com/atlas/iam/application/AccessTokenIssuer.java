package com.atlas.iam.application;

// Importamos librerias
import java.util.List;
import java.util.UUID;

/**
 * Contrato para emitir access tokens. Los casos de uso piden un token
 * sin saber que por debajo es un JWT firmado con RSA.
 */

public interface AccessTokenIssuer {

    /**
     * Emite un access token de vida corta.
     *
     * @param userId                 id del usuario autenticado
     * @param authenticationMethods  cómo se autenticó (por ejemplo "pwd")
     */

    AccessToken issue(UUID userId, List<String> authenticationMethods);
}