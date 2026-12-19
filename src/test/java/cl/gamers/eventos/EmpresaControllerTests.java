package cl.gamers.eventos;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EmpresaControllerTests {

    private final EmpresaRepositorio empresas = mock(EmpresaRepositorio.class);
    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final MarcaRepositorio marcas = mock(MarcaRepositorio.class);
    private final EventoRepositorio eventos = mock(EventoRepositorio.class);

    private MockMvc mvc;
    private Usuario duena;
    private Empresa empresa;
    private Evento evento;
    private Marca marca;

    private static RequestPostProcessor autenticado(String username) {
        Authentication auth = new UsernamePasswordAuthenticationToken(username, "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_EMPRESA")));
        return request -> { request.setUserPrincipal(auth); return request; };
    }

    @BeforeEach void preparar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new EmpresaController(empresas, usuarios, marcas, eventos))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .setValidator(validador).build();

        duena = new Usuario("duena", "duena@gg.cl", "hash", "Dueña", Set.of(Rol.GAMER));
        empresa = new Empresa("Pixel Corp", "Accesorios gamer", "https://pixel.cl", duena);
        evento = new Evento("festival-x", "Festival X", "Festival", "Videojuegos", "Chile", "Centro Gamer",
                LocalDateTime.of(2026, 6, 1, 12, 0), "Familiar", "Resumen", "Descripción");
        ReflectionTestUtils.setField(evento, "id", 7L);
        marca = new Marca("Pixel Nube Real", "Descripción original", "/media/logo.png", empresa)
                .conContenido(Set.of(SeccionSitio.INICIO), Set.of(evento));

        when(empresas.findByUsuarioUsername(anyString())).thenReturn(Optional.empty());
        when(empresas.findByUsuarioUsername("duena")).thenReturn(Optional.of(empresa));
        when(usuarios.findByUsername(anyString())).thenReturn(Optional.empty());
        when(usuarios.findByUsername("duena")).thenReturn(Optional.of(duena));
        when(marcas.findByEmpresaUsuarioUsernameOrderByIdAsc("duena")).thenReturn(List.of(marca));
        when(eventos.findAll()).thenReturn(List.of(evento));
        when(eventos.findAllById(any())).thenReturn(List.of(evento));
    }

    @Test void elFormularioDeRegistroDeEmpresaSeMuestraVacio() throws Exception {
        mvc.perform(get("/empresa/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-registro"))
                .andExpect(model().attributeExists("empresa"));
    }

    @Test void registroDeEmpresaCreaLaEmpresaAgregaRolYGuardaElUsuario() throws Exception {
        Usuario nueva = new Usuario("nueva", "nueva@gg.cl", "hash", "Nueva Empresa", Set.of(Rol.GAMER));
        when(usuarios.findByUsername("nueva")).thenReturn(Optional.of(nueva));

        mvc.perform(post("/empresa/registro").with(autenticado("nueva"))
                        .param("nombre", " Nueva Empresa ")
                        .param("descripcion", " Accesorios gamer ")
                        .param("sitioWeb", "https://nueva.cl"))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("empresaRegistrada", true));

        ArgumentCaptor<Empresa> captor = ArgumentCaptor.forClass(Empresa.class);
        verify(empresas).save(captor.capture());
        Empresa guardada = captor.getValue();
        assertEquals("Nueva Empresa", guardada.getNombre());
        assertEquals("Accesorios gamer", guardada.getDescripcion());
        assertEquals("https://nueva.cl", guardada.getSitioWeb());
        assertSame(nueva, guardada.getUsuario());
        assertTrue(nueva.getRoles().contains(Rol.EMPRESA));
        verify(usuarios).save(nueva);
    }

    @Test void registroDeEmpresaConDatosInvalidosVuelveAlFormularioSinGuardar() throws Exception {
        mvc.perform(post("/empresa/registro").with(autenticado("nueva"))
                        .param("nombre", "")
                        .param("sitioWeb", "javascript:alert(1)"))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-registro"))
                .andExpect(model().attributeHasFieldErrors("empresa", "nombre", "sitioWeb"));

        verify(empresas, never()).save(any());
        verify(usuarios, never()).save(any());
    }

    @Test void usuarioQueYaTieneEmpresaEsRedirigidoAlPanelSinDuplicarla() throws Exception {
        mvc.perform(post("/empresa/registro").with(autenticado("duena"))
                        .param("nombre", "Otra Empresa")
                        .param("descripcion", "No debe reemplazar la existente")
                        .param("sitioWeb", "https://otra.cl"))
                .andExpect(redirectedUrl("/empresa"));

        verify(empresas, never()).save(any());
        verify(usuarios, never()).save(any());
    }

    @Test void elPanelMuestraLosDatosYLasMarcasDeLaEmpresa() throws Exception {
        mvc.perform(get("/empresa").with(autenticado("duena")))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-panel"))
                .andExpect(model().attribute("empresa", empresa))
                .andExpect(model().attribute("marcas", List.of(marca)));
    }

    @Test void elPanelSinEmpresaRegistradaDevuelve404() throws Exception {
        mvc.perform(get("/empresa").with(autenticado("sin-empresa")))
                .andExpect(status().isNotFound());
    }

    @Test void elFormularioDeMarcaNuevaSeMuestraConSeccionesYEventos() throws Exception {
        MvcResult result = mvc.perform(get("/empresa/marcas").with(autenticado("duena")))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(model().attribute("edicion", false))
                .andExpect(model().attribute("eventos", List.of(evento)))
                .andReturn();

        assertArrayEquals(SeccionSitio.values(), (SeccionSitio[]) result.getModelAndView().getModel().get("secciones"));
        assertNotNull(result.getModelAndView().getModel().get("marca"));
    }

    @Test void crearMarcaGuardaSeccionesYEventosYRedirigeAlPanel() throws Exception {
        mvc.perform(post("/empresa/marcas").with(autenticado("duena"))
                        .param("nombre", " Marca Nueva ")
                        .param("descripcion", " Descripción de la marca ")
                        .param("logoUrl", "/media/nuevo-logo.png")
                        .param("secciones", "INICIO", "EVENTO")
                        .param("eventos", "7"))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("marcaGuardada", "Marca creada correctamente."));

        ArgumentCaptor<Marca> captor = ArgumentCaptor.forClass(Marca.class);
        verify(marcas).save(captor.capture());
        Marca guardada = captor.getValue();
        assertEquals("Marca Nueva", guardada.getNombre());
        assertEquals("Descripción de la marca", guardada.getDescripcion());
        assertEquals("/media/nuevo-logo.png", guardada.getLogoUrl());
        assertSame(empresa, guardada.getEmpresa());
        assertEquals(Set.of(SeccionSitio.INICIO, SeccionSitio.EVENTO), guardada.getSecciones());
        assertEquals(Set.of(evento), guardada.getEventos());
        verify(eventos).findAllById(Set.of(7L));
    }

    @Test void crearMarcaSinEventosGuardaColeccionVacia() throws Exception {
        mvc.perform(post("/empresa/marcas").with(autenticado("duena"))
                        .param("nombre", "Marca Sin Eventos")
                        .param("descripcion", "Solo publicidad de portada")
                        .param("secciones", "INICIO"))
                .andExpect(redirectedUrl("/empresa"));

        ArgumentCaptor<Marca> captor = ArgumentCaptor.forClass(Marca.class);
        verify(marcas).save(captor.capture());
        assertTrue(captor.getValue().getEventos().isEmpty());
        assertEquals(Set.of(SeccionSitio.INICIO), captor.getValue().getSecciones());
        verify(eventos, never()).findAllById(any());
    }

    @Test void crearMarcaConDatosInvalidosVuelveAlFormularioSinGuardar() throws Exception {
        mvc.perform(post("/empresa/marcas").with(autenticado("duena"))
                        .param("nombre", "")
                        .param("descripcion", "")
                        .param("logoUrl", "ftp://logo.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(model().attribute("edicion", false))
                .andExpect(model().attributeHasFieldErrors("marca", "nombre", "descripcion", "logoUrl", "secciones"));

        verify(marcas, never()).save(any());
    }

    @Test void elFormularioDeEdicionPrecargaLaMarcaPropia() throws Exception {
        when(marcas.findById(1L)).thenReturn(Optional.of(marca));

        MvcResult result = mvc.perform(get("/empresa/marcas/1/editar").with(autenticado("duena")))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(model().attribute("edicion", true))
                .andExpect(model().attribute("marcaId", 1L))
                .andReturn();

        MarcaForm form = (MarcaForm) result.getModelAndView().getModel().get("marca");
        assertEquals("Pixel Nube Real", form.getNombre());
        assertEquals("Descripción original", form.getDescripcion());
        assertEquals("/media/logo.png", form.getLogoUrl());
        assertEquals(Set.of(SeccionSitio.INICIO), form.getSecciones());
        assertEquals(Set.of(7L), form.getEventos());
        verify(marcas, never()).save(any());
    }

    @Test void editarMarcaPropiaActualizaDatosSeccionesYEventos() throws Exception {
        when(marcas.findById(1L)).thenReturn(Optional.of(marca));

        mvc.perform(post("/empresa/marcas/1/editar").with(autenticado("duena"))
                        .param("nombre", "Pixel Actualizada")
                        .param("descripcion", "Descripción actualizada")
                        .param("logoUrl", "https://cdn.example/logo.png")
                        .param("secciones", "EVENTO", "PERFIL")
                        .param("eventos", "7"))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("marcaGuardada", "Marca actualizada correctamente."));

        verify(marcas).save(marca);
        assertEquals("Pixel Actualizada", marca.getNombre());
        assertEquals("Descripción actualizada", marca.getDescripcion());
        assertEquals("https://cdn.example/logo.png", marca.getLogoUrl());
        assertEquals(Set.of(SeccionSitio.EVENTO, SeccionSitio.PERFIL), marca.getSecciones());
        assertEquals(Set.of(evento), marca.getEventos());
    }

    @Test void editarMarcaConDatosInvalidosVuelveAlFormularioSinGuardar() throws Exception {
        when(marcas.findById(1L)).thenReturn(Optional.of(marca));

        mvc.perform(post("/empresa/marcas/1/editar").with(autenticado("duena"))
                        .param("nombre", "")
                        .param("descripcion", "")
                        .param("logoUrl", "no-es-url"))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(model().attribute("edicion", true))
                .andExpect(model().attribute("marcaId", 1L))
                .andExpect(model().attributeHasFieldErrors("marca", "nombre", "descripcion", "logoUrl", "secciones"));

        verify(marcas, never()).save(any());
        assertEquals("Pixel Nube Real", marca.getNombre());
    }

    @Test void empresaNoPuedeEditarLaMarcaDeOtra() throws Exception {
        when(marcas.findById(1L)).thenReturn(Optional.of(marca));

        mvc.perform(get("/empresa/marcas/1/editar").with(autenticado("intrusa")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/empresa/marcas/1/editar").with(autenticado("intrusa"))
                        .param("nombre", "Nombre Intruso")
                        .param("descripcion", "Descripción intrusa")
                        .param("secciones", "INICIO"))
                .andExpect(status().isForbidden());

        verify(marcas, never()).save(any());
        assertEquals("Pixel Nube Real", marca.getNombre());
    }

    @Test void editarUnaMarcaInexistenteDevuelve404() throws Exception {
        when(marcas.findById(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/empresa/marcas/99/editar").with(autenticado("duena")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/empresa/marcas/99/editar").with(autenticado("duena"))
                        .param("nombre", "No Existe")
                        .param("descripcion", "No Existe")
                        .param("secciones", "INICIO"))
                .andExpect(status().isNotFound());

        verify(marcas, never()).save(any());
    }
}
