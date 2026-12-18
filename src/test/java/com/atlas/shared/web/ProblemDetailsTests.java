package com.atlas.shared.web;

// Importamos libreriasmvn -B verify
import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** Todas las respuestas de error siguen el formato RFC 9457 e incluyen el correlationId. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProblemDetailsTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenIssuer issuer;

    @Test
    void requestWithoutTokenGetsAProblemJson401() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/api/v1/cualquier-cosa"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse();

        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("WWW-Authenticate")).startsWith("Bearer");
        assertThat(response.getContentAsString())
                .contains("\"status\":401")
                .contains("correlationId");
    }

    @Test
    void requestWithAnInvalidTokenGetsAProblemJson401() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer esto-no-es-un-jwt"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse();

        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("correlationId");
    }

    @Test
    void unknownRouteWithAValidTokenGetsAProblemJson404() throws Exception {
        String token = issuer.issue(UUID.randomUUID(), List.of("pwd")).value();

        MockHttpServletResponse response = mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andReturn().getResponse();

        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString())
                .contains("\"status\":404")
                .contains("correlationId");
    }
}