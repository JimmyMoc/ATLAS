package com.atlas.shared.web;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import com.atlas.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** El identificador de correlación se genera, se respeta y se sanea. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CorrelationIdTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatesAnIdWhenTheClientSendsNone() throws Exception {
        String id = mockMvc.perform(get("/actuator/health"))
                .andReturn().getResponse().getHeader("X-Correlation-Id");

        assertThat(id).isNotBlank();
        // lo generado es un UUID válido (si no lo fuera, esto lanzaría una excepción)
        assertThat(UUID.fromString(id)).isNotNull();
    }

    @Test
    void echoesAValidClientId() throws Exception {
        mockMvc.perform(get("/actuator/health").header("X-Correlation-Id", "pedido-1234"))
                .andExpect(header().string("X-Correlation-Id", "pedido-1234"));
    }

    @Test
    void replacesAnUnsafeClientId() throws Exception {
        String unsafe = "id con espacios <script>";

        String id = mockMvc.perform(get("/actuator/health").header("X-Correlation-Id", unsafe))
                .andReturn().getResponse().getHeader("X-Correlation-Id");

        // no se acepta lo que envió el cliente: se reemplaza por un UUID nuevo
        assertThat(id).isNotEqualTo(unsafe);
        assertThat(UUID.fromString(id)).isNotNull();
    }
}