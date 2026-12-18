package com.atlas.iam.infrastructure.web;

// Importamos librerias
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlas.TestcontainersConfiguration;
import com.atlas.iam.application.PasswordHasher;
import com.atlas.iam.domain.User;
import com.atlas.iam.domain.UserRepository;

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

/**
 * Pruebas de extremo a extremo: peticiones HTTP reales contra la aplicación
 * completa y PostgreSQL. Recorren login, uso del token, refresh, reutilización
 * y cierre de sesión.
 */

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTests {

    private static final String PASSWORD = "Clave-Segura-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordHasher hasher;

    // --- Ayudas ---

    private String newUser() {
        String email = "api." + UUID.randomUUID() + "@example.com";
        users.save(User.register(email, hasher.hash(PASSWORD)));
        return email;
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return postJson("/api/v1/auth/refresh", "{\"refreshToken\":\"" + refreshToken + "\"}");
    }

    private String bodyOf(MvcResult result) throws Exception {
        // Jackson escribe en UTF-8: se lee igual para no estropear las tildes
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    // Extrae un campo de texto del JSON de respuesta
    private String field(MvcResult result, String name) throws Exception {
        String body = bodyOf(result);
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]*)\"").matcher(body);
        assertThat(matcher.find()).as("campo " + name + " en " + body).isTrue();
        return matcher.group(1);
    }

    // --- Login ---

    @Test
    void loginReturnsTokensAndTheAccessTokenOpensProtectedRoutes() throws Exception {
        MvcResult result = login(newUser(), PASSWORD)
                .andExpect(status().isOk())
                .andReturn();

        assertThat(field(result, "tokenType")).isEqualTo("Bearer");
        assertThat(field(result, "refreshToken")).isNotBlank();
        assertThat(result.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).contains("no-store");

        // El access token pasa la seguridad: llega al 404 de una ruta inexistente
        mockMvc.perform(get("/api/v1/cualquier-cosa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + field(result, "accessToken")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownEmailAndWrongPasswordGetTheSameGenericAnswer() throws Exception {
        String email = newUser();

        MvcResult wrongPassword = login(email, "incorrecta").andExpect(status().isUnauthorized()).andReturn();
        MvcResult unknownEmail = login("nadie." + UUID.randomUUID() + "@example.com", PASSWORD)
                .andExpect(status().isUnauthorized()).andReturn();

        // No se puede deducir qué correos existen
        assertThat(bodyOf(wrongPassword)).contains("Credenciales inválidas");
        assertThat(bodyOf(unknownEmail)).contains("Credenciales inválidas");
        assertThat(wrongPassword.getResponse().getHeader("WWW-Authenticate")).startsWith("Bearer");
    }

    @Test
    void invalidBodyGetsA400WithTheFailingFields() throws Exception {
        MvcResult result = postJson("/api/v1/auth/login", "{\"email\":\"\",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andReturn();

        assertThat(bodyOf(result)).contains("\"errors\"").contains("\"field\":\"email\"");
    }

    @Test
    void malformedJsonGetsA400() throws Exception {
        postJson("/api/v1/auth/login", "{esto no es json").andExpect(status().isBadRequest());
    }

    @Test
    void accountLocksAfterFiveFailedAttemptsEvenWithTheRightPassword() throws Exception {
        String email = newUser();

        for (int i = 0; i < 5; i++) {
            login(email, "incorrecta").andExpect(status().isUnauthorized());
        }

        // Ya bloqueada: la contraseña correcta tampoco entra
        login(email, PASSWORD).andExpect(status().isUnauthorized());
    }

    // --- Refresh ---

    @Test
    void refreshRotatesTheTokenAndReusingTheOldOneKillsTheSession() throws Exception {
        MvcResult first = login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn();
        String firstRefresh = field(first, "refreshToken");

        MvcResult second = refresh(firstRefresh).andExpect(status().isOk()).andReturn();
        String secondRefresh = field(second, "refreshToken");
        assertThat(secondRefresh).isNotEqualTo(firstRefresh);

        // Alguien reutiliza el primero: se rechaza y se revoca toda la familia
        refresh(firstRefresh).andExpect(status().isUnauthorized());
        // Incluso el token legítimo más nuevo deja de servir
        refresh(secondRefresh).andExpect(status().isUnauthorized());
    }

    // --- Logout ---

    @Test
    void logoutClosesTheSession() throws Exception {
        MvcResult session = login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn();
        String refreshToken = field(session, "refreshToken");

        postJson("/api/v1/auth/logout", "{\"refreshToken\":\"" + refreshToken + "\"}")
                .andExpect(status().isNoContent());

        refresh(refreshToken).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutWithAnUnknownTokenStillAnswers204() throws Exception {
        postJson("/api/v1/auth/logout", "{\"refreshToken\":\"no-existe\"}")
                .andExpect(status().isNoContent());
    }

    @Test
    void logoutAllRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout-all")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutAllClosesEverySessionOfTheUser() throws Exception {
        String email = newUser();
        MvcResult sessionA = login(email, PASSWORD).andExpect(status().isOk()).andReturn();
        MvcResult sessionB = login(email, PASSWORD).andExpect(status().isOk()).andReturn();

        mockMvc.perform(post("/api/v1/auth/logout-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + field(sessionA, "accessToken")))
                .andExpect(status().isNoContent());

        refresh(field(sessionA, "refreshToken")).andExpect(status().isUnauthorized());
        refresh(field(sessionB, "refreshToken")).andExpect(status().isUnauthorized());
    }
}