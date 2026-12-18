package cl.gamers.eventos;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventoEdicionControllerTests {

    private final EventoRepositorio eventos = mock(EventoRepositorio.class);
    private final AlmacenFotos fotos = mock(AlmacenFotos.class);
    private final Authentication creadorAuth = new UsernamePasswordAuthenticationToken(
            "organizador", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ORGANIZADOR")));
    private final Authentication otroAuth = new UsernamePasswordAuthenticationToken(
            "otro", "N/A", List.of(new SimpleGrantedAuthority("ROLE_GAMER")));
    private final Authentication adminAuth = new UsernamePasswordAuthenticationToken(
            "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    private MockMvc mvc;
    private Usuario creador;
    private Evento evento;

    @BeforeEach void preparar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new EventoEdicionController(eventos, fotos))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .setValidator(validador).build();
        creador = new Usuario("organizador", "organizador@gg.cl", "$2a$10$hash", "Organizador Demo",
                Set.of(Rol.ORGANIZADOR));
        evento = new Evento("festival-pixel", "Festival Pixel", "Festival", "Videojuegos", "Chile",
                "Centro Gamer", LocalDateTime.of(2026, 5, 10, 18, 30), "Familiar",
                "Resumen original", "Descripción original")
                .conDetalle("Av. Alameda 123, Santiago", "GG Comunidad", "Pixel Nube",
                        true, false, true, false, "/media/original.png", "https://youtu.be/original");
        evento.setCreador(creador);
        evento.setPublicado(true);
        when(eventos.findBySlugConCreador("festival-pixel")).thenReturn(Optional.of(evento));
    }

    private MockHttpServletRequestBuilder conCampos(MockHttpServletRequestBuilder request, String nombre) {
        return request
                .param("nombre", nombre)
                .param("categoria", "Torneo")
                .param("juego", "Valorant")
                .param("pais", "Perú")
                .param("lugar", "Arena Nueva")
                .param("direccion", "Calle Nueva 456")
                .param("fechaInicio", "2026-07-20T20:00")
                .param("experiencia", "Avanzada")
                .param("resumen", "Resumen actualizado")
                .param("descripcion", "Descripción actualizada")
                .param("organizadores", "Nuevos Organizadores")
                .param("expositores", "Nuevos Expositores")
                .param("locomocion", "true")
                .param("alojamiento", "true")
                .param("videoUrl", "https://youtu.be/actualizado");
    }

    @Test void creadorVeElFormularioPrecargadoConLosDatosDelEvento() throws Exception {
        mvc.perform(get("/eventos/festival-pixel/editar").principal(creadorAuth))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attribute("edicion", true))
                .andExpect(model().attribute("slug", "festival-pixel"))
                .andExpect(result -> {
                    EventoForm form = (EventoForm) result.getModelAndView().getModel().get("evento");
                    assertEquals("Festival Pixel", form.getNombre());
                    assertEquals("Festival", form.getCategoria());
                    assertEquals("Videojuegos", form.getJuego());
                    assertEquals("Chile", form.getPais());
                    assertEquals("Centro Gamer", form.getLugar());
                    assertEquals("Av. Alameda 123, Santiago", form.getDireccion());
                    assertEquals(LocalDateTime.of(2026, 5, 10, 18, 30), form.getFechaInicio());
                    assertEquals("Familiar", form.getExperiencia());
                    assertEquals("Resumen original", form.getResumen());
                    assertEquals("Descripción original", form.getDescripcion());
                    assertEquals("GG Comunidad", form.getOrganizadores());
                    assertEquals("Pixel Nube", form.getExpositores());
                    assertTrue(form.isEstacionamiento());
                    assertFalse(form.isLocomocion());
                    assertTrue(form.isComidas());
                    assertFalse(form.isAlojamiento());
                    assertEquals("https://youtu.be/original", form.getVideoUrl());
                });
        verify(eventos, never()).save(any());
    }

    @Test void creadorActualizaElEventoConservaSlugYCreadorYRedirigeConMensajeFlash() throws Exception {
        mvc.perform(conCampos(post("/eventos/festival-pixel/editar").principal(creadorAuth), "Festival Actualizado"))
                .andExpect(redirectedUrl("/eventos/festival-pixel"))
                .andExpect(flash().attribute("mensaje", "Evento actualizado correctamente."));

        ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(captor.capture());
        Evento guardado = captor.getValue();
        assertEquals("festival-pixel", guardado.getSlug());
        assertSame(creador, guardado.getCreador());
        assertTrue(guardado.isPublicado());
        assertEquals("Festival Actualizado", guardado.getNombre());
        assertEquals("Torneo", guardado.getCategoria());
        assertEquals("Valorant", guardado.getJuego());
        assertEquals("Perú", guardado.getPais());
        assertEquals("Arena Nueva", guardado.getLugar());
        assertEquals("Calle Nueva 456", guardado.getDireccion());
        assertEquals(LocalDateTime.of(2026, 7, 20, 20, 0), guardado.getFechaInicio());
        assertEquals("Avanzada", guardado.getExperiencia());
        assertEquals("Resumen actualizado", guardado.getResumen());
        assertEquals("Descripción actualizada", guardado.getDescripcion());
        assertEquals("Nuevos Organizadores", guardado.getOrganizadores());
        assertEquals("Nuevos Expositores", guardado.getExpositores());
        assertFalse(guardado.isEstacionamiento());
        assertTrue(guardado.isLocomocion());
        assertFalse(guardado.isComidas());
        assertTrue(guardado.isAlojamiento());
        assertEquals("https://youtu.be/actualizado", guardado.getVideoUrl());
        assertEquals("/media/original.png", guardado.getImagenUrl());
        verifyNoInteractions(fotos);
    }

    @Test void usuarioAutenticadoQueNoEsCreadorRecibe403YNoModificaNada() throws Exception {
        mvc.perform(get("/eventos/festival-pixel/editar").principal(otroAuth))
                .andExpect(status().isForbidden());
        mvc.perform(conCampos(post("/eventos/festival-pixel/editar").principal(otroAuth), "Intruso"))
                .andExpect(status().isForbidden());

        verify(eventos, never()).save(any());
        assertEquals("Festival Pixel", evento.getNombre());
        assertEquals("Resumen original", evento.getResumen());
    }

    @Test void administradorPuedeEditarCualquierEvento() throws Exception {
        mvc.perform(get("/eventos/festival-pixel/editar").principal(adminAuth))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"));

        mvc.perform(conCampos(post("/eventos/festival-pixel/editar").principal(adminAuth), "Editado Por Admin"))
                .andExpect(redirectedUrl("/eventos/festival-pixel"));

        verify(eventos).save(evento);
        assertEquals("Editado Por Admin", evento.getNombre());
        assertSame(creador, evento.getCreador());
        assertEquals("festival-pixel", evento.getSlug());
    }

    @Test void datosInvalidosVuelvenAlFormularioSinGuardar() throws Exception {
        mvc.perform(post("/eventos/festival-pixel/editar").principal(creadorAuth)
                        .param("nombre", "ab")
                        .param("resumen", "x".repeat(301))
                        .param("videoUrl", "javascript:alert(1)")
                        .param("fechaInicio", "no-es-fecha"))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attribute("edicion", true))
                .andExpect(model().attribute("slug", "festival-pixel"))
                .andExpect(model().attributeHasFieldErrors("evento", "nombre", "categoria", "juego", "pais",
                        "lugar", "direccion", "fechaInicio", "experiencia", "resumen", "descripcion", "videoUrl"));

        verify(eventos, never()).save(any());
        assertEquals("Festival Pixel", evento.getNombre());
    }

    @Test void fotoInvalidaVuelveAlFormularioSinGuardarNiCambiarLaImagen() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("foto", "animado.gif", "image/gif", new byte[]{1});
        when(fotos.guardar(any(MultipartFile.class)))
                .thenThrow(new IllegalArgumentException("Formato no permitido: usa PNG, JPG o WebP"));

        mvc.perform(conCampos(multipart("/eventos/festival-pixel/editar").file(archivo).principal(creadorAuth),
                        "Con Foto Mala"))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attributeHasFieldErrors("evento", "foto"));

        verify(eventos, never()).save(any());
        assertEquals("/media/original.png", evento.getImagenUrl());
    }

    @Test void fotoValidaSeGuardaYReemplazaLaImagenDelEvento() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("foto", "nueva.png", "image/png", new byte[]{1, 2, 3});
        when(fotos.guardar(any(MultipartFile.class))).thenReturn("/media/nueva-uuid.png");

        mvc.perform(conCampos(multipart("/eventos/festival-pixel/editar").file(archivo).principal(creadorAuth),
                        "Con Foto Nueva"))
                .andExpect(redirectedUrl("/eventos/festival-pixel"));

        verify(fotos).guardar(archivo);
        verify(eventos).save(evento);
        assertEquals("/media/nueva-uuid.png", evento.getImagenUrl());
    }

    @Test void editarUnEventoInexistenteDevuelve404() throws Exception {
        when(eventos.findBySlugConCreador("no-existe")).thenReturn(Optional.empty());

        mvc.perform(get("/eventos/no-existe/editar").principal(adminAuth))
                .andExpect(status().isNotFound());
        mvc.perform(conCampos(post("/eventos/no-existe/editar").principal(adminAuth), "No Existe"))
                .andExpect(status().isNotFound());
        verify(eventos, never()).save(any());
    }
}
