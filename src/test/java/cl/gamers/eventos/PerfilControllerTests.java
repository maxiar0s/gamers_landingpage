package cl.gamers.eventos;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PerfilControllerTests {

    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private Usuario player;
    private MockMvc mvc;

    private static RequestPostProcessor autenticado(String username) {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn(username);
        return request -> { request.setUserPrincipal(auth); return request; };
    }

    @BeforeEach void preparar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new PerfilController(usuarios))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .setValidator(validador).build();
        player = new Usuario("player", "player@gg.cl", "hash", "Player Demo", Set.of(Rol.GAMER));
        player.actualizarPerfil("Player Demo", "/avatars/player.png", Set.of("Valorant", "Retro"), true, false);
        when(usuarios.findByUsername("player")).thenReturn(Optional.of(player));
    }

    @Test void elFormularioMuestraLosDatosActualesDelUsuario() throws Exception {
        mvc.perform(get("/perfil").with(autenticado("player")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeExists("usuario"))
                .andExpect(model().attribute("perfil",
                        org.hamcrest.Matchers.hasProperty("juegos", org.hamcrest.Matchers.is("Retro, Valorant"))))
                .andExpect(model().attribute("perfil",
                        org.hamcrest.Matchers.hasProperty("avatarUrl", org.hamcrest.Matchers.is("/avatars/player.png"))));
    }

    @Test void guardarActualizaElPerfilYRedirige() throws Exception {
        mvc.perform(post("/perfil").with(autenticado("player"))
                        .param("nombreCompleto", "Player Renombrado")
                        .param("avatarUrl", "/avatars/nuevo.png")
                        .param("juegos", "Minecraft, Retro, Retro")
                        .param("notificacionesEmail", "true")
                        .param("notificacionesPush", "true"))
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("perfilActualizado", true));

        assertEquals("Player Renombrado", player.getNombreCompleto());
        assertEquals("/avatars/nuevo.png", player.getAvatarUrl());
        assertEquals(Set.of("Minecraft", "Retro"), player.getJuegosInteres());
        assertEquals(true, player.isNotificacionesPush());
        verify(usuarios).save(player);
    }

    @Test void unNombreVacioVuelveAlFormularioSinGuardar() throws Exception {
        mvc.perform(post("/perfil").with(autenticado("player"))
                        .param("nombreCompleto", "")
                        .param("juegos", "Valorant")
                        .param("notificacionesEmail", "true"))
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeHasFieldErrors("perfil", "nombreCompleto"));
        verify(usuarios, never()).save(any());
        assertEquals("Player Demo", player.getNombreCompleto());
    }
}
