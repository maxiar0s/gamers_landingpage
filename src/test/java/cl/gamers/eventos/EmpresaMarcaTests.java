package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EmpresaMarcaTests {

    private static Evento evento() {
        return new Evento("festival-marca", "Festival Marca", "Festival", "Videojuegos", "Chile",
                "Centro Gamer", LocalDateTime.of(2026, 5, 10, 18, 30), "Familiar",
                "Resumen", "Descripción");
    }

    @Test void empresaGuardaSusDatosYUsuarioDueno() {
        Usuario duena = new Usuario("duena", "duena@gg.cl", "hash", "Dueña", Set.of(Rol.GAMER));
        Empresa empresa = new Empresa("Pixel Corp", "Accesorios gamer", "https://pixel.example", duena);

        assertNull(empresa.getId());
        assertEquals("Pixel Corp", empresa.getNombre());
        assertEquals("Accesorios gamer", empresa.getDescripcion());
        assertEquals("https://pixel.example", empresa.getSitioWeb());
        assertSame(duena, empresa.getUsuario());
    }

    @Test void marcaGuardaSusDatosYCopiaSeccionesYEventos() {
        Empresa empresa = new Empresa("Pixel Corp", "Accesorios gamer", "https://pixel.example",
                new Usuario("duena", "duena@gg.cl", "hash", "Dueña", Set.of(Rol.GAMER)));
        Marca marca = new Marca("Pixel Nube Real", "Descripción de marca", "/media/logo.png", empresa);
        Evento evento = evento();
        Set<SeccionSitio> secciones = new HashSet<>(Set.of(SeccionSitio.INICIO));
        Set<Evento> eventos = new HashSet<>(Set.of(evento));

        Marca conContenido = marca.conContenido(secciones, eventos);

        assertSame(marca, conContenido);
        assertNull(marca.getId());
        assertEquals("Pixel Nube Real", marca.getNombre());
        assertEquals("Descripción de marca", marca.getDescripcion());
        assertEquals("/media/logo.png", marca.getLogoUrl());
        assertSame(empresa, marca.getEmpresa());

        secciones.clear();
        eventos.clear();
        assertEquals(Set.of(SeccionSitio.INICIO), marca.getSecciones());
        assertEquals(Set.of(evento), marca.getEventos());
    }

    @Test void marcaConContenidoNuloUsaColeccionesVacias() {
        Empresa empresa = new Empresa("Pixel Corp", "Desc", null,
                new Usuario("duena", "duena@gg.cl", "hash", "Dueña", Set.of(Rol.GAMER)));
        Marca marca = new Marca("Marca", "Desc", null, empresa).conContenido(null, null);

        assertTrue(marca.getSecciones().isEmpty());
        assertTrue(marca.getEventos().isEmpty());
    }

    @Test void marcaActualizarReemplazaTodosLosCampos() {
        Empresa empresa = new Empresa("Pixel Corp", "Desc", null,
                new Usuario("duena", "duena@gg.cl", "hash", "Dueña", Set.of(Rol.GAMER)));
        Marca marca = new Marca("Marca", "Desc", null, empresa);
        Evento evento = evento();

        marca.actualizar("Marca Nueva", "Descripción nueva", "https://cdn.example/logo.png",
                Set.of(SeccionSitio.EVENTO), Set.of(evento));

        assertEquals("Marca Nueva", marca.getNombre());
        assertEquals("Descripción nueva", marca.getDescripcion());
        assertEquals("https://cdn.example/logo.png", marca.getLogoUrl());
        assertEquals(Set.of(SeccionSitio.EVENTO), marca.getSecciones());
        assertEquals(Set.of(evento), marca.getEventos());
    }

    @Test void seccionesDelSitioSonLasTresEsperadas() {
        assertArrayEquals(new SeccionSitio[]{SeccionSitio.INICIO, SeccionSitio.EVENTO, SeccionSitio.PERFIL},
                SeccionSitio.values());
    }

    @Test void formulariosExponenSusCampos() {
        EmpresaForm empresaForm = new EmpresaForm();
        empresaForm.setNombre("Empresa");
        empresaForm.setDescripcion("Descripción");
        empresaForm.setSitioWeb("https://empresa.example");
        assertEquals("Empresa", empresaForm.getNombre());
        assertEquals("Descripción", empresaForm.getDescripcion());
        assertEquals("https://empresa.example", empresaForm.getSitioWeb());

        MarcaForm marcaForm = new MarcaForm();
        marcaForm.setNombre("Marca");
        marcaForm.setDescripcion("Descripción de marca");
        marcaForm.setLogoUrl("https://cdn.example/logo.png");
        marcaForm.setSecciones(Set.of(SeccionSitio.INICIO, SeccionSitio.PERFIL));
        marcaForm.setEventos(Set.of(4L, 9L));

        assertEquals("Marca", marcaForm.getNombre());
        assertEquals("Descripción de marca", marcaForm.getDescripcion());
        assertEquals("https://cdn.example/logo.png", marcaForm.getLogoUrl());
        assertEquals(Set.of(SeccionSitio.INICIO, SeccionSitio.PERFIL), marcaForm.getSecciones());
        assertEquals(Set.of(4L, 9L), marcaForm.getEventos());
    }
}
