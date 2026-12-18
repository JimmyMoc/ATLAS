package com.atlas.iam.infrastructure.security;

// Importamos librerías
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.application.AccessTokenIssuer;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

// Añadimos estos imports

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.http.MediaType;

/**
 * Prueba de integración de la cadena de seguridad. Todavía no hay controladores,
 * así que se usan rutas inexistentes: la seguridad actúa antes de buscar el
 * controlador. 401 = la seguridad lo detuvo; 404 = la seguridad lo dejó pasar.
 */

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityConfigTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenIssuer issuer;

    @Test
    void protectedRouteWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/cualquier-cosa"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRouteWithGarbageTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer esto-no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRouteWithValidTokenPassesSecurity() throws Exception {
        String token = issuer.issue(UUID.randomUUID(), List.of("pwd")).value();

        // Pasó la seguridad; no hay controlador, por eso llega un 404
        mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void authRoutesAreOpenToAnonymousUsers() throws Exception {
        // Pública: sin token no recibe 401. Un cuerpo vacío provoca un 400 de validación.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}