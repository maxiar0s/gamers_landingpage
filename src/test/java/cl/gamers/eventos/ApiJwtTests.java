package cl.gamers.eventos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Contrato HTTP de la API REST con JWT (Semana 8):
 * login devuelve token, la API pública no exige token y la privada sí.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ApiJwtTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String loginToken(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(notNullValue()))
                .andReturn();
        JsonNode body = json.readTree(result.getResponse().getContentAsString());
        assertEquals(username, body.path("username").asText());
        assertFalse(body.path("token").asText().isBlank());
        return body.path("token").asText();
    }

    @Test void loginConCredencialesValidasDevuelveTokenJwt() throws Exception {
        String token = loginToken("player", "pixel123");
        assertEquals(3, token.split("\\.").length, "Un JWT tiene header.payload.firma");
    }

    @Test void loginDeLosTresUsuariosDemoDevuelveToken() throws Exception {
        assertNotNull(loginToken("organizador", "arena123"));
        assertNotNull(loginToken("invitado", "retro123"));
    }

    @Test void loginConContrasenaIncorrectaDevuelve401SinToken() throws Exception {
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"player\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test void loginSinCredencialesDevuelve400() throws Exception {
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test void apiPublicaDeEventosNoExigeTokenYBuscaEnBD() throws Exception {
        mvc.perform(get("/api/eventos").param("q", "Pixel"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Festival Pixel Santiago")))
                .andExpect(content().string(containsString("\"slug\":\"pixel-santiago\"")));
    }

    @Test void apiPrivadaSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/eventos/pixel-santiago"))
                .andExpect(status().isUnauthorized());
    }

    @Test void apiPrivadaConTokenDevuelveElEvento() throws Exception {
        String token = loginToken("player", "pixel123");
        mvc.perform(get("/api/eventos/pixel-santiago").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Centro Cultural GAM")));
    }

    @Test void apiPrivadaConTokenFalsoDevuelve401() throws Exception {
        mvc.perform(get("/api/eventos/pixel-santiago").header("Authorization", "Bearer token.falso.invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test void apiPrivadaSlugInexistenteConTokenDevuelve404() throws Exception {
        String token = loginToken("player", "pixel123");
        mvc.perform(get("/api/eventos/no-existe").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
