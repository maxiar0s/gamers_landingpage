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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventoNuevoControllerTests {

    private final EventoRepositorio eventos = mock(EventoRepositorio.class);
    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final AlmacenFotos fotos = mock(AlmacenFotos.class);
    private final Authentication autenticacion = new UsernamePasswordAuthenticationToken(
            "organizador", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ORGANIZADOR")));
    private MockMvc mvc;
    private Usuario creador;

    @BeforeEach void preparar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new EventoNuevoController(eventos, usuarios, fotos))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .setValidator(validador).build();
        creador = new Usuario("organizador", "organizador@gg.cl", "$2a$10$hash", "Organizador Demo", java.util.Set.of(Rol.ORGANIZADOR));
        when(usuarios.findByUsername("organizador")).thenReturn(Optional.of(creador));
        when(eventos.findBySlug(anyString())).thenReturn(Optional.empty());
    }

    private MockHttpServletRequestBuilder eventoValido() {
        return eventoValido("Festival Pixel Demo");
    }

    private MockHttpServletRequestBuilder eventoValido(String nombre) {
        return post("/eventos/nuevo").principal(autenticacion)
                .param("nombre", nombre)
                .param("categoria", "Festival")
                .param("juego", "Videojuegos")
                .param("pais", "Chile")
                .param("lugar", "Centro Gamer")
                .param("direccion", "Av. Alameda 123, Santiago")
                .param("fechaInicio", "2026-05-10T18:30")
                .param("experiencia", "Familiar")
                .param("resumen", "Resumen del evento")
                .param("descripcion", "Descripción completa del evento")
                .param("organizadores", "GG Comunidad")
                .param("expositores", "Pixel Nube")
                .param("estacionamiento", "true")
                .param("comidas", "true")
                .param("videoUrl", "https://youtu.be/demo");
    }

    @Test void elFormularioSeMuestraVacio() throws Exception {
        mvc.perform(get("/eventos/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attributeExists("evento"));
    }

    @Test void unEventoValidoGuardaSlugCreadorPublicadoYRedirigeAlDetalle() throws Exception {
        mvc.perform(eventoValido())
                .andExpect(redirectedUrl("/eventos/festival-pixel-demo"));

        ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(captor.capture());
        Evento guardado = captor.getValue();
        assertEquals("festival-pixel-demo", guardado.getSlug());
        assertEquals("Festival Pixel Demo", guardado.getNombre());
        assertEquals("Av. Alameda 123, Santiago", guardado.getDireccion());
        assertEquals(LocalDateTime.of(2026, 5, 10, 18, 30), guardado.getFechaInicio());
        assertEquals("GG Comunidad", guardado.getOrganizadores());
        assertEquals("Pixel Nube", guardado.getExpositores());
        assertTrue(guardado.isEstacionamiento());
        assertFalse(guardado.isLocomocion());
        assertTrue(guardado.isComidas());
        assertFalse(guardado.isAlojamiento());
        assertNull(guardado.getImagenUrl());
        assertEquals("https://youtu.be/demo", guardado.getVideoUrl());
        assertTrue(guardado.isPublicado());
        assertSame(creador, guardado.getCreador());
    }

    @Test void generaSlugSinAcentosYAgregaSufijoUnicoSiExiste() throws Exception {
        Evento existente = new Evento("torneo-de-invierno-nandu-mas", "N", "C", "J", "Chile", "L",
                LocalDateTime.now(), "Familiar", "R", "D");
        when(eventos.findBySlug("torneo-de-invierno-nandu-mas")).thenReturn(Optional.of(existente));
        when(eventos.findBySlug("torneo-de-invierno-nandu-mas-2")).thenReturn(Optional.of(existente));
        when(eventos.findBySlug("torneo-de-invierno-nandu-mas-3")).thenReturn(Optional.empty());

        mvc.perform(eventoValido("Torneo de Invierno: Ñandú & Más!"))
                .andExpect(redirectedUrl("/eventos/torneo-de-invierno-nandu-mas-3"));

        ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(captor.capture());
        assertEquals("torneo-de-invierno-nandu-mas-3", captor.getValue().getSlug());
    }

    @Test void nombreSinLetrasUsaSlugEvento() throws Exception {
        mvc.perform(eventoValido("!!!"))
                .andExpect(redirectedUrl("/eventos/evento"));

        ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(captor.capture());
        assertEquals("evento", captor.getValue().getSlug());
    }

    @Test void fotoValidaSeGuardaYSuUrlSeAsignaAlEvento() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("foto", "pixel.png", "image/png", new byte[]{1, 2, 3});
        when(fotos.guardar(any(MultipartFile.class))).thenReturn("/media/uuid.png");

        mvc.perform(multipart("/eventos/nuevo").file(archivo).principal(autenticacion)
                        .param("nombre", "Evento Con Foto").param("categoria", "Festival")
                        .param("juego", "Retro").param("pais", "Chile").param("lugar", "Sede")
                        .param("direccion", "Calle 1").param("fechaInicio", "2026-06-01T12:00")
                        .param("experiencia", "Familiar").param("resumen", "Resumen")
                        .param("descripcion", "Descripción"))
                .andExpect(redirectedUrl("/eventos/evento-con-foto"));

        verify(fotos).guardar(archivo);
        ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(captor.capture());
        assertEquals("/media/uuid.png", captor.getValue().getImagenUrl());
    }

    @Test void fotoInvalidaVuelveAlFormularioSinGuardarElEvento() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("foto", "animado.gif", "image/gif", new byte[]{1});
        when(fotos.guardar(any(MultipartFile.class)))
                .thenThrow(new IllegalArgumentException("Formato no permitido: usa PNG, JPG o WebP"));

        mvc.perform(multipart("/eventos/nuevo").file(archivo).principal(autenticacion)
                        .param("nombre", "Evento Con Foto Mala").param("categoria", "Festival")
                        .param("juego", "Retro").param("pais", "Chile").param("lugar", "Sede")
                        .param("direccion", "Calle 1").param("fechaInicio", "2026-06-01T12:00")
                        .param("experiencia", "Familiar").param("resumen", "Resumen")
                        .param("descripcion", "Descripción"))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attributeHasFieldErrors("evento", "foto"));

        verify(eventos, never()).save(any());
    }

    @Test void datosInvalidosYVideoNoHttpSeRechazanSinGuardar() throws Exception {
        mvc.perform(post("/eventos/nuevo").principal(autenticacion)
                        .param("nombre", "ab")
                        .param("resumen", "x".repeat(301))
                        .param("videoUrl", "javascript:alert(1)")
                        .param("fechaInicio", "no-es-fecha"))
                .andExpect(status().isOk())
                .andExpect(view().name("nuevo-evento"))
                .andExpect(model().attributeHasFieldErrors("evento", "nombre", "categoria", "juego", "pais",
                        "lugar", "direccion", "fechaInicio", "experiencia", "resumen", "descripcion", "videoUrl"));

        verify(eventos, never()).save(any());
        verify(usuarios, never()).findByUsername(anyString());
    }

    @Test void creadorInexistenteLanzaError() throws Exception {
        when(usuarios.findByUsername("organizador")).thenReturn(Optional.empty());

        assertThrows(Exception.class, () -> mvc.perform(eventoValido()));

        verify(eventos, never()).save(any());
    }
}
