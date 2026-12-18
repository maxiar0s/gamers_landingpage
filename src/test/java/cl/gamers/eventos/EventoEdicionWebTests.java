package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integración real de edición: autorización por creador/ADMIN, persistencia y ausencia de LazyInitializationException. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:evento-edicion-web;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class EventoEdicionWebTests {

    @Autowired MockMvc mvc;
    @Autowired EventoRepositorio eventos;
    @Autowired JdbcTemplate jdbc;

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private String registrarUsuario(String username) throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username)
                        .param("email", username + "@gg.cl")
                        .param("nombreCompleto", "Usuario Integración")
                        .param("password", "clave-segura-123")
                        .param("confirmarPassword", "clave-segura-123"))
                .andExpect(redirectedUrl("/login"));
        return username;
    }

    private MockHttpServletRequestBuilder camposEvento(MockHttpServletRequestBuilder request, String nombre) {
        return camposEvento(request, nombre, "Resumen original de integración",
                "Descripción original de integración", "Av. Alameda 227, Santiago", "https://youtu.be/original");
    }

    private MockHttpServletRequestBuilder camposEvento(MockHttpServletRequestBuilder request, String nombre,
                                                       String resumen, String descripcion, String direccion,
                                                       String videoUrl) {
        return request
                .param("nombre", nombre)
                .param("categoria", "Festival")
                .param("juego", "Videojuegos")
                .param("pais", "Chile")
                .param("lugar", "Centro Gamer")
                .param("direccion", direccion)
                .param("fechaInicio", "2026-08-15T10:30")
                .param("experiencia", "Familiar")
                .param("resumen", resumen)
                .param("descripcion", descripcion)
                .param("organizadores", "GG Comunidad")
                .param("expositores", "Pixel Nube")
                .param("estacionamiento", "true")
                .param("videoUrl", videoUrl);
    }

    private String crearEvento(String username, String nombre, String slug) throws Exception {
        mvc.perform(camposEvento(post("/eventos/nuevo").with(csrf()).with(user(username)), nombre))
                .andExpect(redirectedUrl("/eventos/" + slug));
        assertTrue(eventos.findBySlug(slug).isPresent());
        return slug;
    }

    @Test
    void creadorEditaYVeSusCambiosEnElDetalleConBaseH2Real() throws Exception {
        String marca = sufijo();
        String username = registrarUsuario("creador-" + marca);
        String nombre = "Edicion E2E " + marca;
        String slug = "edicion-e2e-" + marca;
        crearEvento(username, nombre, slug);

        mvc.perform(get("/eventos/" + slug).with(user(username)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/eventos/" + slug + "/editar\"")))
                .andExpect(content().string(containsString(">Editar</a>")));

        mvc.perform(get("/eventos/" + slug + "/editar").with(user(username)))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(content().string(containsString("action=\"/eventos/" + slug + "/editar\"")))
                .andExpect(content().string(containsString("value=\"" + nombre + "\"")))
                .andExpect(content().string(containsString("Guardar cambios")));

        mvc.perform(camposEvento(post("/eventos/" + slug + "/editar").with(csrf()).with(user(username)),
                        "Edicion E2E Actualizada " + marca, "Resumen actualizado de integración",
                        "Descripción actualizada de integración", "Nueva Dirección 999",
                        "https://youtu.be/actualizado"))
                .andExpect(redirectedUrl("/eventos/" + slug))
                .andExpect(flash().attribute("mensaje", "Evento actualizado correctamente."));

        Evento actualizado = eventos.findBySlug(slug).orElseThrow();
        assertEquals(slug, actualizado.getSlug(), "El slug no cambia al editar");
        assertEquals("Edicion E2E Actualizada " + marca, actualizado.getNombre());
        assertEquals("Resumen actualizado de integración", actualizado.getResumen());
        assertEquals("Nueva Dirección 999", actualizado.getDireccion());
        assertEquals("https://youtu.be/actualizado", actualizado.getVideoUrl());
        String dueno = jdbc.queryForObject(
                "SELECT u.username FROM eventos e JOIN usuarios u ON u.id = e.creador_id WHERE e.slug = ?",
                String.class, slug);
        assertEquals(username, dueno, "El creador no cambia al editar");

        mvc.perform(get("/eventos/" + slug).with(user(username)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edicion E2E Actualizada " + marca)))
                .andExpect(content().string(containsString("Resumen actualizado de integración")))
                .andExpect(content().string(containsString("Descripción actualizada de integración")))
                .andExpect(content().string(containsString("Nueva Dirección 999")))
                .andExpect(content().string(containsString("https://youtu.be/actualizado")));
    }

    @Test
    void usuarioAutenticadoQueNoEsCreadorRecibe403YNoModificaNiVeElEnlaceEditar() throws Exception {
        String marca = sufijo();
        String username = registrarUsuario("dueno-" + marca);
        String nombre = "Evento Protegido " + marca;
        String slug = "evento-protegido-" + marca;
        crearEvento(username, nombre, slug);

        mvc.perform(get("/eventos/" + slug + "/editar").with(user("intruso")))
                .andExpect(status().isForbidden());
        mvc.perform(camposEvento(post("/eventos/" + slug + "/editar").with(csrf()).with(user("intruso")),
                        "Nombre Intruso"))
                .andExpect(status().isForbidden());

        assertEquals(nombre, eventos.findBySlug(slug).orElseThrow().getNombre());
        mvc.perform(get("/eventos/" + slug).with(user("intruso")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/editar"))))
                .andExpect(content().string(containsString(nombre)));
    }

    @Test
    void visitanteAnonimoEsRedirigidoAlLoginParaEditar() throws Exception {
        mvc.perform(get("/eventos/pixel-santiago/editar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void administradorPuedeEditarCualquierEvento() throws Exception {
        String marca = sufijo();
        String username = registrarUsuario("creador-admin-" + marca);
        String nombre = "Evento Admin " + marca;
        String slug = "evento-admin-" + marca;
        crearEvento(username, nombre, slug);

        mvc.perform(get("/eventos/" + slug + "/editar").with(user("admin-editor").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(content().string(containsString(nombre)));

        mvc.perform(camposEvento(post("/eventos/" + slug + "/editar").with(csrf())
                        .with(user("admin-editor").roles("ADMIN")), "Evento Editado Por Admin " + marca))
                .andExpect(redirectedUrl("/eventos/" + slug));

        assertEquals("Evento Editado Por Admin " + marca, eventos.findBySlug(slug).orElseThrow().getNombre());
        mvc.perform(get("/eventos/" + slug).with(user("admin-editor").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/eventos/" + slug + "/editar\"")));
    }
}
