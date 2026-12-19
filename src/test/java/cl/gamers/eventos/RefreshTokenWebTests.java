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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Integración real con H2 propia (como RegistroWebTests): login → refresh → reuso del viejo → 401. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:refresh-web;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class RefreshTokenWebTests {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode postJson(String path, String content, String bearer) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(content);
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        MvcResult result = mvc.perform(request).andReturn();
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString());
    }

    @Test void flujoLoginRefreshYReusoDelTokenViejoDevuelve401() throws Exception {
        JsonNode login = postJson("/api/login",
                "{\"username\":\"player\",\"password\":\"pixel123\"}", null);
        String accessInicial = login.path("token").asText();
        String refreshInicial = login.path("refreshToken").asText();
        assertFalse(accessInicial.isBlank());
        assertFalse(refreshInicial.isBlank());

        JsonNode renovado = postJson("/api/refresh",
                "{\"refreshToken\":\"" + refreshInicial + "\"}", null);
        String accessRenovado = renovado.path("token").asText();
        String refreshRenovado = renovado.path("refreshToken").asText();
        assertNotEquals(accessInicial, accessRenovado);
        assertNotEquals(refreshInicial, refreshRenovado);

        MvcResult reuso = mvc.perform(post("/api/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshInicial + "\"}"))
                .andReturn();
        assertEquals(401, reuso.getResponse().getStatus(), "El refresh viejo ya fue rotado");
        assertEquals(MediaType.APPLICATION_JSON_VALUE, reuso.getResponse().getContentType());

        MvcResult trasReuso = mvc.perform(post("/api/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshRenovado + "\"}"))
                .andReturn();
        assertEquals(401, trasReuso.getResponse().getStatus(), "La familia completa quedó revocada");
    }
}
