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

/**
 * Pruebas de extremo a extremo del login con el refresh token en cookie HttpOnly.
 * Las propiedades se fijan aquí para que no dependan de variables de entorno.
 */
@SpringBootTest(properties = {
        "atlas.security.web.refresh-cookie-secure=true",
        "atlas.security.web.allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTests {

    private static final String PASSWORD = "Clave-Segura-123";
    private static final String COOKIE = "atlas_refresh";
    private static final String GOOD_ORIGIN = "http://localhost:5173";
    private static final String BAD_ORIGIN = "https://sitio-malicioso.example";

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

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    // POST a una ruta que usa la cookie; origin == null simula un cliente que no es navegador
    private ResultActions postWithCookie(String path, String cookieValue, String origin) throws Exception {
        MockHttpServletRequestBuilder request = post(path);
        if (cookieValue != null) {
            request.cookie(new Cookie(COOKIE, cookieValue));
        }
        if (origin != null) {
            request.header(HttpHeaders.ORIGIN, origin);
        }
        return mockMvc.perform(request);
    }

    private ResultActions refresh(String cookieValue) throws Exception {
        return postWithCookie("/api/v1/auth/refresh", cookieValue, GOOD_ORIGIN);
    }

    private String bodyOf(MvcResult result) throws Exception {
        // Jackson escribe en UTF-8: se lee igual para no estropear las tildes
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String setCookieHeader(MvcResult result) {
        String header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header).as("encabezado Set-Cookie").isNotNull();
        return header;
    }

    // Valor de la cookie de refresh que dejó una respuesta
    private String cookieValue(MvcResult result) {
        Matcher matcher = Pattern.compile(COOKIE + "=([^;]+)").matcher(setCookieHeader(result));
        assertThat(matcher.find()).as("cookie " + COOKIE + " con valor").isTrue();
        return matcher.group(1);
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
    void loginReturnsTheAccessTokenInTheBodyAndTheRefreshTokenOnlyInAHardenedCookie() throws Exception {
        MvcResult result = login(newUser(), PASSWORD)
                .andExpect(status().isOk())
                .andReturn();

        assertThat(field(result, "tokenType")).isEqualTo("Bearer");
        // El refresh token NO aparece en el cuerpo: el JavaScript de la página nunca lo ve
        assertThat(bodyOf(result)).doesNotContain("refreshToken");
        assertThat(result.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).contains("no-store");

        String cookie = setCookieHeader(result);
        assertThat(cookie)
                .contains(COOKIE + "=")
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Strict")
                .contains("Path=/api/v1/auth")
                .contains("Max-Age=");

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
    }

    @Test
    void invalidBodyGetsA400WithTheFailingFields() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertThat(bodyOf(result)).contains("\"errors\"").contains("\"field\":\"email\"");
    }

    @Test
    void malformedJsonGetsA400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest());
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
    void refreshRotatesTheCookieAndReusingTheOldOneKillsTheSession() throws Exception {
        String first = cookieValue(login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn());

        MvcResult renewed = refresh(first).andExpect(status().isOk()).andReturn();
        String second = cookieValue(renewed);
        assertThat(second).isNotEqualTo(first);
        assertThat(bodyOf(renewed)).contains("accessToken").doesNotContain("refreshToken");

        // Alguien reutiliza la primera cookie: se rechaza y el navegador recibe la orden de borrarla
        MvcResult reuse = refresh(first).andExpect(status().isUnauthorized()).andReturn();
        assertThat(setCookieHeader(reuse)).contains("Max-Age=0");

        // Toda la familia quedó revocada: incluso la cookie más nueva deja de servir
        refresh(second).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshWithoutCookieIsRejected() throws Exception {
        postWithCookie("/api/v1/auth/refresh", null, GOOD_ORIGIN).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshFromAForeignOriginIsRejectedWithoutSpendingTheToken() throws Exception {
        String cookie = cookieValue(login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn());

        // CSRF: otra web intenta renovar la sesión usando la cookie del usuario
        postWithCookie("/api/v1/auth/refresh", cookie, BAD_ORIGIN).andExpect(status().isForbidden());

        // El token no se gastó: desde el origen legítimo sigue funcionando
        refresh(cookie).andExpect(status().isOk());
    }

    @Test
    void clientsThatAreNotBrowsersCanOmitTheOriginHeader() throws Exception {
        String cookie = cookieValue(login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn());

        postWithCookie("/api/v1/auth/refresh", cookie, null).andExpect(status().isOk());
    }

    // --- Logout ---

    @Test
    void logoutClosesTheSessionAndClearsTheCookie() throws Exception {
        String cookie = cookieValue(login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn());

        MvcResult result = postWithCookie("/api/v1/auth/logout", cookie, GOOD_ORIGIN)
                .andExpect(status().isNoContent()).andReturn();

        assertThat(setCookieHeader(result)).contains("Max-Age=0");
        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutFromAForeignOriginIsRejectedAndTheSessionSurvives() throws Exception {
        String cookie = cookieValue(login(newUser(), PASSWORD).andExpect(status().isOk()).andReturn());

        postWithCookie("/api/v1/auth/logout", cookie, BAD_ORIGIN).andExpect(status().isForbidden());

        refresh(cookie).andExpect(status().isOk());
    }

    @Test
    void logoutWithoutCookieStillAnswers204() throws Exception {
        postWithCookie("/api/v1/auth/logout", null, GOOD_ORIGIN).andExpect(status().isNoContent());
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

        refresh(cookieValue(sessionA)).andExpect(status().isUnauthorized());
        refresh(cookieValue(sessionB)).andExpect(status().isUnauthorized());
    }
}