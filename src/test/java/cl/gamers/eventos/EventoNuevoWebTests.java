package cl.gamers.eventos;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integración real: /eventos/nuevo exige login, persiste el evento creado y publica su foto en /media/**. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:evento-nuevo-web;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class EventoNuevoWebTests {

    private static final Path MEDIA_DIR = crearDirectorioMedia();

    @DynamicPropertySource
    static void mediaPropia(DynamicPropertyRegistry registry) {
        registry.add("app.media.dir", () -> MEDIA_DIR.toString());
    }

    @AfterAll
    static void limpiarMedia() throws IOException {
        if (!Files.exists(MEDIA_DIR)) {
            return;
        }
        try (Stream<Path> rutas = Files.walk(MEDIA_DIR)) {
            rutas.sorted(Comparator.reverseOrder()).forEach(ruta -> {
                try {
                    Files.deleteIfExists(ruta);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
        }
    }

    private static Path crearDirectorioMedia() {
        try {
            return Files.createTempDirectory("gg-evento-media-");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired EventoRepositorio eventos;
    @Autowired JdbcTemplate jdbc;

    private String usuarioUnico() {
        return "organizador-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test void nuevoEventoExigeLoginYNoSeConfundeConLaFichaDetalle() throws Exception {
        mvc.perform(get("/eventos/nuevo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mvc.perform(get("/eventos/nuevo").with(user("organizador")))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(content().string(containsString("action=\"/eventos/nuevo\"")))
                .andExpect(content().string(containsString("name=\"direccion\"")))
                .andExpect(content().string(containsString("name=\"foto\"")));
    }

    @Test void usuarioAutenticadoCreaEventoConFotoYQuedaVisibleEnSuFichaYEnMedia() throws Exception {
        String username = usuarioUnico();
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username)
                        .param("email", username + "@gg.cl")
                        .param("nombreCompleto", "Organizador Integración")
                        .param("password", "clave-segura-123")
                        .param("confirmarPassword", "clave-segura-123"))
                .andExpect(redirectedUrl("/login"));

        byte[] imagen = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile foto = new MockMultipartFile("foto", "galeria.png", "image/png", imagen);
        mvc.perform(multipart("/eventos/nuevo").file(foto).with(csrf()).with(user(username))
                        .param("nombre", "Festival Integracion Galeria")
                        .param("categoria", "Festival")
                        .param("juego", "Videojuegos")
                        .param("pais", "Chile")
                        .param("lugar", "Centro Cultural GAM")
                        .param("direccion", "Av. Alameda 227, Santiago")
                        .param("fechaInicio", "2026-08-15T10:30")
                        .param("experiencia", "Familiar")
                        .param("resumen", "Resumen del festival de integración")
                        .param("descripcion", "Detalle visible en la ficha del evento.")
                        .param("organizadores", "GG Comunidad")
                        .param("expositores", "Pixel Nube")
                        .param("estacionamiento", "true")
                        .param("videoUrl", "https://www.youtube.com/watch?v=integracion"))
                .andExpect(redirectedUrl("/eventos/festival-integracion-galeria"));

        Evento guardado = eventos.findBySlug("festival-integracion-galeria").orElseThrow();
        assertTrue(guardado.isPublicado());
        assertEquals("Av. Alameda 227, Santiago", guardado.getDireccion());
        assertEquals("https://www.youtube.com/watch?v=integracion", guardado.getVideoUrl());
        assertNotNull(guardado.getImagenUrl());
        assertTrue(guardado.getImagenUrl().startsWith("/media/"), guardado.getImagenUrl());
        assertTrue(guardado.getImagenUrl().endsWith(".png"), guardado.getImagenUrl());

        String archivoEsperado = guardado.getImagenUrl().substring("/media/".length());
        assertTrue(Files.exists(MEDIA_DIR.resolve(archivoEsperado)), "La foto se guarda con nombre UUID");
        assertArrayEquals(imagen, Files.readAllBytes(MEDIA_DIR.resolve(archivoEsperado)));

        String dueno = jdbc.queryForObject(
                "SELECT u.username FROM eventos e JOIN usuarios u ON u.id = e.creador_id WHERE e.slug = ?",
                String.class, "festival-integracion-galeria");
        assertEquals(username, dueno, "El creador es el usuario autenticado");

        mvc.perform(get("/eventos/festival-integracion-galeria").with(user(username)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Festival Integracion Galeria")))
                .andExpect(content().string(containsString("Detalle visible en la ficha del evento.")))
                .andExpect(content().string(containsString("Av. Alameda 227, Santiago")))
                .andExpect(content().string(containsString(guardado.getImagenUrl())))
                .andExpect(content().string(containsString("https://www.youtube.com/watch?v=integracion")));

        mvc.perform(get(guardado.getImagenUrl()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(imagen));
    }
}
