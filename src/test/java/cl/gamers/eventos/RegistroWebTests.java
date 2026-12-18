package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integración real: seguridad web, formularios y persistencia en H2. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:registro-web;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class RegistroWebTests {

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepositorio usuarios;

    private String usuarioUnico() { return "jugador-" + UUID.randomUUID().toString().substring(0, 8); }

    @Test void registroEsPublicoYPerfilExigeIniciarSesion() throws Exception {
        mvc.perform(get("/registro")).andExpect(status().isOk());
        mvc.perform(get("/perfil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test void unRegistroValidoPersisteElUsuarioYPermiteIniciarSesion() throws Exception {
        String username = usuarioUnico();
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username)
                        .param("email", username + "@gg.cl")
                        .param("nombreCompleto", "Jugador Nuevo")
                        .param("password", "clave-segura-123")
                        .param("confirmarPassword", "clave-segura-123"))
                .andExpect(redirectedUrl("/login"));

        Usuario guardado = usuarios.findByUsername(username).orElseThrow();
        assertNotEquals("clave-segura-123", guardado.getPassword(), "BCrypt codifica la clave");
        assertTrue(guardado.getPassword().startsWith("$2"), "El hash es BCrypt");
        assertEquals(Set.of(Rol.GAMER), guardado.getRoles());

        mvc.perform(post("/login").with(csrf())
                        .param("username", username).param("password", "clave-segura-123"))
                .andExpect(redirectedUrl("/"));
    }

    @Test void elPerfilDelUsuarioAutenticadoSeActualiza() throws Exception {
        String username = usuarioUnico();
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username).param("email", username + "@gg.cl")
                        .param("nombreCompleto", "Jugador Perfil")
                        .param("password", "clave-segura-123").param("confirmarPassword", "clave-segura-123"))
                .andExpect(redirectedUrl("/login"));

        mvc.perform(post("/perfil").with(csrf()).with(user(username))
                        .param("nombreCompleto", "Jugador Actualizado")
                        .param("avatarUrl", "/avatars/x.png")
                        .param("juegos", "Valorant, Retro")
                        .param("notificacionesEmail", "true"))
                .andExpect(redirectedUrl("/perfil"));

        Usuario actualizado = usuarios.findByUsername(username).orElseThrow();
        assertEquals("Jugador Actualizado", actualizado.getNombreCompleto());
        assertEquals(Set.of("Valorant", "Retro"), actualizado.getJuegosInteres());
        assertEquals("/avatars/x.png", actualizado.getAvatarUrl());
    }

    @Test void elRegistroRechazaUnCorreoYaUsado() throws Exception {
        String username = usuarioUnico();
        String email = username + "@gg.cl";
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username).param("email", email)
                        .param("nombreCompleto", "Primero")
                        .param("password", "clave-segura-123").param("confirmarPassword", "clave-segura-123"))
                .andExpect(redirectedUrl("/login"));

        mvc.perform(post("/registro").with(csrf())
                        .param("username", usuarioUnico()).param("email", email)
                        .param("nombreCompleto", "Segundo")
                        .param("password", "clave-segura-123").param("confirmarPassword", "clave-segura-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"));
    }
}
