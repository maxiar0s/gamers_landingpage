package cl.gamers.eventos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Contrato HTTP del flujo de tokens (T8/S8): login con refresh, rotación, detección de reuso,
 * expiración/revocación, logout y almacenamiento hasheado del refresh.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class RefreshJwtApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    private JsonNode login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(notNullValue()))
                .andExpect(jsonPath("$.refreshToken").value(notNullValue()))
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private MvcResult refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andReturn();
    }

    private JsonNode refreshOk(String refreshToken) throws Exception {
        MvcResult result = refresh(refreshToken);
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString());
    }

    private static String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private long usuarioId(String username) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE username = ?", Long.class, username);
    }

    private void insertarToken(String token, long usuarioId, String familia, LocalDateTime expira,
                               boolean revocado) throws Exception {
        LocalDateTime ahora = LocalDateTime.now();
        jdbc.update("INSERT INTO refresh_tokens (token_hash, usuario_id, jti, familia, expira, revocado, creado) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                sha256(token), usuarioId, UUID.randomUUID().toString(), familia,
                Timestamp.valueOf(expira), revocado, Timestamp.valueOf(ahora.minusDays(8)));
    }

    @Test void loginDevuelveAccessYRefreshYElRefreshRotaEInvalidaElViejo() throws Exception {
        JsonNode sesion = login("player", "pixel123");
        assertEquals("Bearer", sesion.path("tokenType").asText());
        assertEquals("player", sesion.path("username").asText());
        assertTrue(sesion.path("roles").toString().contains("GAMER"));
        String accessViejo = sesion.path("token").asText();
        String refreshViejo = sesion.path("refreshToken").asText();
        assertFalse(accessViejo.isBlank());
        assertFalse(refreshViejo.isBlank());
        assertNotEquals(accessViejo, refreshViejo);

        JsonNode renovado = refreshOk(refreshViejo);
        String accessNuevo = renovado.path("token").asText();
        String refreshNuevo = renovado.path("refreshToken").asText();
        assertEquals("Bearer", renovado.path("tokenType").asText());
        assertEquals("player", renovado.path("username").asText());
        assertFalse(accessNuevo.isBlank());
        assertFalse(refreshNuevo.isBlank());
        assertNotEquals(accessViejo, accessNuevo);
        assertNotEquals(refreshViejo, refreshNuevo);

        assertEquals(401, refresh(refreshViejo).getResponse().getStatus(),
                "El refresh rotado deja de servir");
    }

    @Test void reusoDeRefreshRotadoDevuelve401YRevocaTodaLaFamilia() throws Exception {
        String refresco1 = login("player", "pixel123").path("refreshToken").asText();
        String refresco2 = refreshOk(refresco1).path("refreshToken").asText();
        String familia = jdbc.queryForObject(
                "SELECT familia FROM refresh_tokens WHERE token_hash = ?", String.class, sha256(refresco1));

        assertEquals(401, refresh(refresco1).getResponse().getStatus(),
                "Reutilizar un refresh ya rotado es un posible robo");

        Integer activos = jdbc.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE familia = ? AND revocado = FALSE",
                Integer.class, familia);
        assertEquals(0, activos, "Toda la familia del refresh debe quedar revocada");
        assertEquals(401, refresh(refresco2).getResponse().getStatus(),
                "El refresh más reciente de la familia también queda revocado");
    }

    @Test void refreshExpiradoDevuelve401() throws Exception {
        String token = "expirado-" + UUID.randomUUID();
        insertarToken(token, usuarioId("player"), UUID.randomUUID().toString(),
                LocalDateTime.now().minusMinutes(1), false);

        MvcResult result = refresh(token);
        assertEquals(401, result.getResponse().getStatus());
        assertTrue(result.getResponse().getContentType().contains(MediaType.APPLICATION_JSON_VALUE));
    }

    @Test void refreshInexistenteDevuelve401() throws Exception {
        MvcResult result = refresh("token-que-no-existe-" + UUID.randomUUID());
        assertEquals(401, result.getResponse().getStatus());
        assertTrue(result.getResponse().getContentType().contains(MediaType.APPLICATION_JSON_VALUE));
    }

    @Test void refreshRevocadoDevuelve401() throws Exception {
        String token = "revocado-" + UUID.randomUUID();
        insertarToken(token, usuarioId("player"), UUID.randomUUID().toString(),
                LocalDateTime.now().plusDays(1), true);

        assertEquals(401, refresh(token).getResponse().getStatus());
    }

    @Test void logoutRevocaElRefreshYDespuesElRefreshFalla() throws Exception {
        JsonNode sesion = login("organizador", "arena123");
        String access = sesion.path("token").asText();
        String refresco = sesion.path("refreshToken").asText();

        mvc.perform(post("/api/logout").header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());

        assertEquals(401, refresh(refresco).getResponse().getStatus());
    }

    @Test void logoutSinTokenDevuelve401Json() throws Exception {
        mvc.perform(post("/api/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test void refreshSinTokenDevuelve400() throws Exception {
        mvc.perform(post("/api/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test void accessTokenLlevaJtiIssAudYExpira() throws Exception {
        String token = login("player", "pixel123").path("token").asText();
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        JsonNode claims = json.readTree(payload);

        assertFalse(claims.path("jti").asText().isBlank(), "El access token debe incluir jti");
        assertEquals("gg-comunidad", claims.path("iss").asText(), "Emisor validado");
        assertTrue(claims.path("aud").toString().contains("gg-comunidad-api"), "Audiencia validada");
        long iat = claims.path("iat").asLong();
        long exp = claims.path("exp").asLong();
        assertTrue(exp > iat, "Debe expirar después de emitirse");
        assertEquals(900L, exp - iat, "Vida corta por defecto: 15 minutos");

        JwtServicio validador = new JwtServicio("test-secret-de-pruebas-con-al-menos-32-caracteres", 900_000);
        var validados = validador.extraerClaims(token);
        assertEquals("gg-comunidad", validados.getIssuer());
        assertTrue(validados.getAudience().contains("gg-comunidad-api"));
        assertNotNull(validados.getId());
    }

    @Test void elRefreshNoSeGuardaEnClaroSinoHasheado() throws Exception {
        String refresco = login("invitado", "retro123").path("refreshToken").asText();
        List<String> hashes = jdbc.queryForList("SELECT token_hash FROM refresh_tokens", String.class);

        assertFalse(hashes.contains(refresco), "El valor en claro nunca se persiste");
        assertTrue(hashes.contains(sha256(refresco)), "Se persiste el SHA-256 del refresh");
        assertTrue(hashes.stream().allMatch(h -> h.length() == 64), "Los hashes SHA-256 miden 64 hex");
    }

    @Test void laApiSigueSiendoStatelessYSinCsrf() throws Exception {
        String token = login("player", "pixel123").path("token").asText();
        MvcResult result = mvc.perform(get("/api/eventos/pixel-santiago")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertNull(result.getRequest().getSession(false), "La API no debe crear sesión HTTP");
    }
}
