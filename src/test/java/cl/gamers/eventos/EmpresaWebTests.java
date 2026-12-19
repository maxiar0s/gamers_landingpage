package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integración real con H2 propia: registro de empresa, CRUD de marcas, autorización y publicidad en home/ficha. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:empresa-web;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class EmpresaWebTests {

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepositorio usuarios;
    @Autowired EmpresaRepositorio empresas;
    @Autowired MarcaRepositorio marcas;
    @Autowired EventoRepositorio eventos;

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private void registrarUsuario(String username, String password) throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("username", username)
                        .param("email", username + "@gg.cl")
                        .param("nombreCompleto", "Usuario Empresa")
                        .param("password", password)
                        .param("confirmarPassword", password))
                .andExpect(redirectedUrl("/login"));
    }

    private MockHttpSession iniciarSesion(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/login").with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session, "El login debe crear la sesión autenticada");
        return session;
    }

    private Marca crearMarcaConEmpresa(String nombre, String descripcion, String logoUrl,
                                       Set<SeccionSitio> secciones, Set<Evento> eventosMarca) {
        String username = "dueno-" + UUID.randomUUID().toString().substring(0, 8);
        Usuario dueno = new Usuario(username, username + "@gg.cl", "hash", "Dueño " + username,
                Set.of(Rol.GAMER));
        dueno.addRol(Rol.EMPRESA);
        dueno = usuarios.save(dueno);
        Empresa empresa = empresas.save(new Empresa("Empresa " + username, "Descripción " + username,
                "https://" + username + ".example", dueno));
        return marcas.save(new Marca(nombre, descripcion, logoUrl, empresa)
                .conContenido(secciones, eventosMarca));
    }

    @Test
    void flujoCompletoRegistroEmpresaCreaMarcaLaMuestraEnHomeYLaEdita() throws Exception {
        String username = "empresa-" + sufijo();
        String password = "clave-segura-123";
        registrarUsuario(username, password);
        MockHttpSession sesionGamer = iniciarSesion(username, password);

        mvc.perform(get("/empresa").session(sesionGamer))
                .andExpect(status().isForbidden());

        mvc.perform(post("/empresa/registro").with(csrf()).session(sesionGamer)
                        .param("nombre", "Empresa Integración " + username)
                        .param("descripcion", "Accesorios gamer de integración")
                        .param("sitioWeb", "https://empresa.example"))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("empresaRegistrada", true));

        Empresa empresa = empresas.findByUsuarioUsername(username).orElseThrow();
        assertEquals("Empresa Integración " + username, empresa.getNombre());
        assertEquals("Accesorios gamer de integración", empresa.getDescripcion());
        assertEquals("https://empresa.example", empresa.getSitioWeb());
        assertEquals(username, empresa.getUsuario().getUsername());
        Usuario guardado = usuarios.findByUsername(username).orElseThrow();
        assertTrue(guardado.getRoles().contains(Rol.GAMER));
        assertTrue(guardado.getRoles().contains(Rol.EMPRESA), "El registro agrega ROLE_EMPRESA");

        mvc.perform(post("/empresa/registro").with(csrf()).session(sesionGamer)
                        .param("nombre", "Empresa Duplicada")
                        .param("descripcion", "No debe crearse")
                        .param("sitioWeb", "https://duplicada.example"))
                .andExpect(redirectedUrl("/empresa"));
        long empresasDelUsuario = empresas.findAll().stream()
                .filter(e -> e.getUsuario().getUsername().equals(username)).count();
        assertEquals(1, empresasDelUsuario, "No se duplica la empresa del usuario");

        MockHttpSession sesionEmpresa = iniciarSesion(username, password);
        mvc.perform(get("/empresa").session(sesionEmpresa))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-panel"))
                .andExpect(content().string(containsString(empresa.getNombre())))
                .andExpect(content().string(containsString("Accesorios gamer de integración")));

        mvc.perform(get("/empresa/marcas").session(sesionEmpresa))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(content().string(containsString("action=\"/empresa/marcas\"")))
                .andExpect(content().string(containsString("value=\"INICIO\"")))
                .andExpect(content().string(containsString("value=\"EVENTO\"")))
                .andExpect(content().string(containsString("value=\"PERFIL\"")));

        Evento evento = eventos.findBySlug("pixel-santiago").orElseThrow();
        String nombreMarca = "Marca Inicio " + username;
        mvc.perform(post("/empresa/marcas").with(csrf()).session(sesionEmpresa)
                        .param("nombre", nombreMarca)
                        .param("descripcion", "Contenido real de la marca")
                        .param("logoUrl", "/media/logo-" + username + ".png")
                        .param("secciones", "INICIO")
                        .param("eventos", evento.getId().toString()))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("marcaGuardada", "Marca creada correctamente."));

        Marca creada = marcas.findByEmpresaUsuarioUsernameOrderByIdAsc(username).get(0);
        assertEquals(nombreMarca, creada.getNombre());
        assertEquals(Set.of(SeccionSitio.INICIO), creada.getSecciones());
        assertEquals(1, creada.getEventos().size());
        assertEquals(evento.getId(), creada.getEventos().iterator().next().getId());

        mvc.perform(get("/empresa").session(sesionEmpresa))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(nombreMarca)))
                .andExpect(content().string(containsString("/empresa/marcas/" + creada.getId() + "/editar")));

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(nombreMarca)))
                .andExpect(content().string(containsString("Contenido real de la marca")))
                .andExpect(content().string(containsString("/media/logo-" + username + ".png")))
                .andExpect(content().string(containsString("https://empresa.example")))
                .andExpect(content().string(not(containsString("Promoción de muestra"))));

        mvc.perform(get("/empresa/marcas/" + creada.getId() + "/editar").session(sesionEmpresa))
                .andExpect(status().isOk())
                .andExpect(view().name("marca-form"))
                .andExpect(content().string(containsString(nombreMarca)))
                .andExpect(content().string(containsString("Guardar cambios")));

        String nombreEditado = "Marca Editada " + username;
        mvc.perform(post("/empresa/marcas/" + creada.getId() + "/editar").with(csrf()).session(sesionEmpresa)
                        .param("nombre", nombreEditado)
                        .param("descripcion", "Descripción editada de la marca")
                        .param("logoUrl", "https://cdn.example/logo.png")
                        .param("secciones", "INICIO", "EVENTO")
                        .param("eventos", evento.getId().toString()))
                .andExpect(redirectedUrl("/empresa"))
                .andExpect(flash().attribute("marcaGuardada", "Marca actualizada correctamente."));

        Marca actualizada = marcas.findById(creada.getId()).orElseThrow();
        assertEquals(nombreEditado, actualizada.getNombre());
        assertEquals("Descripción editada de la marca", actualizada.getDescripcion());
        assertEquals("https://cdn.example/logo.png", actualizada.getLogoUrl());
        assertEquals(Set.of(SeccionSitio.INICIO, SeccionSitio.EVENTO), actualizada.getSecciones());
        assertEquals(1, actualizada.getEventos().size());
        assertEquals(evento.getId(), actualizada.getEventos().iterator().next().getId());

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(nombreEditado)));

        mvc.perform(get("/eventos/pixel-santiago").with(user(username).roles("GAMER", "EMPRESA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(nombreEditado)))
                .andExpect(content().string(containsString("Descripción editada de la marca")));
    }

    @Test
    void rutasDeEmpresaExigenLoginYRolEmpresa() throws Exception {
        mvc.perform(get("/empresa/registro"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/empresa"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/empresa/marcas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mvc.perform(get("/empresa/registro").with(user("gamer-sin-empresa").roles("GAMER")))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-registro"));

        mvc.perform(get("/empresa").with(user("gamer-sin-empresa").roles("GAMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/empresa/marcas").with(user("gamer-sin-empresa").roles("GAMER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/empresa/marcas").with(csrf()).with(user("gamer-sin-empresa").roles("GAMER"))
                        .param("nombre", "Marca No Autorizada")
                        .param("descripcion", "No debe guardarse")
                        .param("secciones", "INICIO"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/empresa/marcas/1/editar").with(user("gamer-sin-empresa").roles("GAMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void homeMuestraSoloMarcasConSeccionInicioYLaFichaLasMarcasEventoDelEvento() throws Exception {
        Evento evento = eventos.findBySlug("pixel-santiago").orElseThrow();
        String marcaInicio = "Marca Portada " + sufijo();
        String marcaEvento = "Marca Evento " + sufijo();
        String marcaPerfil = "Marca Perfil " + sufijo();

        Marca inicio = crearMarcaConEmpresa(marcaInicio, "Visible en portada",
                "https://cdn.example/inicio.png", Set.of(SeccionSitio.INICIO), Set.of());
        Marca enEvento = crearMarcaConEmpresa(marcaEvento, "Visible en la ficha del evento",
                "https://cdn.example/evento.png", Set.of(SeccionSitio.EVENTO), Set.of(evento));
        crearMarcaConEmpresa(marcaPerfil, "Solo visible en perfiles",
                "https://cdn.example/perfil.png", Set.of(SeccionSitio.PERFIL), Set.of());

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(marcaInicio)))
                .andExpect(content().string(containsString("Visible en portada")))
                .andExpect(content().string(containsString("https://cdn.example/inicio.png")))
                .andExpect(content().string(containsString(inicio.getEmpresa().getSitioWeb())))
                .andExpect(content().string(not(containsString(marcaEvento))))
                .andExpect(content().string(not(containsString(marcaPerfil))));

        mvc.perform(get("/eventos/pixel-santiago").with(user("visitante-ficha").roles("GAMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(marcaEvento)))
                .andExpect(content().string(containsString("Visible en la ficha del evento")))
                .andExpect(content().string(not(containsString(marcaPerfil))))
                .andExpect(content().string(not(containsString(enEvento.getEmpresa().getNombre()))));
    }

    @Test
    void unaEmpresaNoPuedeEditarLaMarcaDeOtra() throws Exception {
        String nombreOriginal = "Marca Propia " + sufijo();
        Marca marca = crearMarcaConEmpresa(nombreOriginal, "Descripción propia",
                "https://cdn.example/propia.png", Set.of(SeccionSitio.INICIO), Set.of());
        String intrusa = "intrusa-" + sufijo();

        mvc.perform(get("/empresa/marcas/" + marca.getId() + "/editar").with(user(intrusa).roles("EMPRESA")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/empresa/marcas/" + marca.getId() + "/editar").with(csrf())
                        .with(user(intrusa).roles("EMPRESA"))
                        .param("nombre", "Marca Secuestrada")
                        .param("descripcion", "No debe guardarse")
                        .param("secciones", "INICIO"))
                .andExpect(status().isForbidden());

        Marca persistida = marcas.findById(marca.getId()).orElseThrow();
        assertEquals(nombreOriginal, persistida.getNombre());
        assertEquals("Descripción propia", persistida.getDescripcion());
    }
}
