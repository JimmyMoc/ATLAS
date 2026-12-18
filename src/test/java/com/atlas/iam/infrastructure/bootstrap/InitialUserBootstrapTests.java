package com.atlas.iam.infrastructure.bootstrap;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.domain.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Arranca la aplicación con el usuario inicial configurado. Como las propiedades
 * son distintas a las de las demás pruebas, Spring crea un contexto nuevo con una
 * base de datos nueva y vacía, y por eso el usuario se crea al arrancar.
 */

@SpringBootTest(properties = {
        "atlas.bootstrap.admin-email=Admin@Example.com",
        "atlas.bootstrap.admin-password=Contrasena-Inicial-123"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class InitialUserBootstrapTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Test
    void theConfiguredUserIsCreatedAtStartupWithANormalizedEmail() {
        assertThat(users.findByEmail("admin@example.com")).isPresent();
    }

    @Test
    void theInitialUserCanLogIn() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.com\",\"password\":\"Contrasena-Inicial-123\"}"))
                .andExpect(status().isOk());
    }
}