package com.atlas.iam.infrastructure.web;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlas.TestcontainersConfiguration;

import jakarta.servlet.http.Cookie;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Registro de extremo a extremo: HTTP real contra la aplicación y PostgreSQL. */
@SpringBootTest(properties = {
        "atlas.security.web.refresh-cookie-secure=true",
        "atlas.security.web.allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RegistrationApiTests {

    private static final String PASSWORD = "Clave-Segura-123";
    private static final String COOKIE = "atlas_refresh";
    private static final String GOOD_ORIGIN = "http://localhost:5173";
    private static final String BAD_ORIGIN = "https://sitio-malicioso.example";

    @Autowired
    private MockMvc mockMvc;

    // --- Ayudas ---

    private String newEmail() {
        return "registro." + UUID.randomUUID() + "@example.com";
    }

    private ResultActions register(String email, String password, String origin) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
        if (origin != null) {
            request.header(HttpHeaders.ORIGIN, origin);
        }
        return mockMvc.perform(request);
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private String bodyOf(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String setCookieHeader(MvcResult result) {
        String header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header).as("encabezado Set-Cookie").isNotNull();
        return header;
    }

    private String cookieValue(MvcResult result) {
        Matcher matcher = Pattern.compile(COOKIE + "=([^;]+)").matcher(setCookieHeader(result));
        assertThat(matcher.find()).as("cookie " + COOKIE + " con valor").isTrue();
        return matcher.group(1);
    }

    private String field(MvcResult result, String name) throws Exception {
        String body = bodyOf(result);
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]*)\"").matcher(body);
        assertThat(matcher.find()).as("campo " + name + " en " + body).isTrue();
        return matcher.group(1);
    }

    // --- Pruebas ---

    @Test
    void registrationCreatesTheAccountAndStartsASession() throws Exception {
        String email = newEmail();

        MvcResult result = register(email, PASSWORD, GOOD_ORIGIN)
                .andExpect(status().isCreated())
                .andReturn();

        // El refresh token NO aparece en el cuerpo: solo en la cookie endurecida
        assertThat(bodyOf(result)).contains("accessToken").doesNotContain("refreshToken");
        assertThat(setCookieHeader(result))
                .contains(COOKIE + "=")
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Strict");

        // El access token abre la puerta de seguridad: llega al 404 de una ruta inexistente
        mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + field(result, "accessToken")))
                .andExpect(status().isNotFound());

        // Y la cuenta existe: se puede iniciar sesión con las mismas credenciales
        login(email, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void theSessionOfANewAccountCanBeRenewedWithItsCookie() throws Exception {
        MvcResult result = register(newEmail(), PASSWORD, GOOD_ORIGIN)
                .andExpect(status().isCreated()).andReturn();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(COOKIE, cookieValue(result)))
                        .header(HttpHeaders.ORIGIN, GOOD_ORIGIN))
                .andExpect(status().isOk());
    }

    @Test
    void anExistingEmailGetsAGenericConflictThatDoesNotRepeatIt() throws Exception {
        String email = newEmail();
        register(email, PASSWORD, GOOD_ORIGIN).andExpect(status().isCreated());

        // El mismo correo con otras mayúsculas
        MvcResult duplicate = register(email.toUpperCase(), PASSWORD, GOOD_ORIGIN)
                .andExpect(status().isConflict())
                .andReturn();

        assertThat(duplicate.getResponse().getContentType()).startsWith("application/problem+json");
        assertThat(bodyOf(duplicate))
                .contains("No se pudo crear la cuenta")
                .doesNotContain(email)
                .doesNotContain(email.toUpperCase());
    }

    @Test
    void aShortPasswordGetsA400WithTheFailingField() throws Exception {
        MvcResult result = register(newEmail(), "corta", GOOD_ORIGIN)
                .andExpect(status().isBadRequest())
                .andReturn();

        assertThat(bodyOf(result)).contains("\"field\":\"password\"");
    }

    @Test
    void anInvalidEmailGetsA400WithTheFailingField() throws Exception {
        MvcResult result = register("sin-arroba", PASSWORD, GOOD_ORIGIN)
                .andExpect(status().isBadRequest())
                .andReturn();

        assertThat(bodyOf(result)).contains("\"field\":\"email\"");
    }

    @Test
    void registrationFromAForeignOriginIsRejectedAndNoAccountIsCreated() throws Exception {
        String email = newEmail();

        register(email, PASSWORD, BAD_ORIGIN).andExpect(status().isForbidden());

        // La cuenta no se creó: el login falla
        login(email, PASSWORD).andExpect(status().isUnauthorized());
    }
}