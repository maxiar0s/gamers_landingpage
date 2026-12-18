package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventoTests {

    private static final LocalDateTime FECHA = LocalDateTime.of(2025, 11, 15, 10, 0);

    private Evento evento() {
        return new Evento("pixel-santiago", "Festival Pixel", "Festival", "Videojuegos", "Chile",
                "Centro Cultural GAM", FECHA, "Familiar", "Resumen", "Descripción");
    }

    @Test void constructorYGettersExponenTodosLosCampos() {
        Evento e = evento();
        assertNull(e.getId(), "El id lo asigna la BD al persistir");
        assertEquals("pixel-santiago", e.getSlug());
        assertEquals("Festival Pixel", e.getNombre());
        assertEquals("Festival", e.getCategoria());
        assertEquals("Videojuegos", e.getJuego());
        assertEquals("Chile", e.getPais());
        assertEquals("Centro Cultural GAM", e.getLugar());
        assertEquals(FECHA, e.getFechaInicio());
        assertEquals("Familiar", e.getExperiencia());
        assertEquals("Resumen", e.getResumen());
        assertEquals("Descripción", e.getDescripcion());
    }

    @Test void laFechaSeMuestraEnTextoLegible() {
        assertEquals("15 de noviembre de 2025, 10:00", evento().getFechaTexto());
    }

    @Test void sinDetalleNoHayServiciosNiMultimediaYElEventoEstaPublicado() {
        Evento e = evento();
        assertTrue(e.getServicios().isEmpty());
        assertNull(e.getDireccion());
        assertNull(e.getImagenUrl());
        assertNull(e.getVideoUrl());
        assertTrue(e.isPublicado());
    }

    @Test void conDetalleCompletaServiciosYMultimedia() {
        Evento e = evento().conDetalle("Av. Alameda 227", "GG Comunidad", "Pixel Nube",
                true, false, true, false, "/media/pixel.jpg", "https://video.ejemplo/clip");
        assertEquals("Av. Alameda 227", e.getDireccion());
        assertEquals("GG Comunidad", e.getOrganizadores());
        assertEquals("Pixel Nube", e.getExpositores());
        assertEquals("/media/pixel.jpg", e.getImagenUrl());
        assertEquals("https://video.ejemplo/clip", e.getVideoUrl());
        assertEquals(List.of("Estacionamiento", "Servicio de comidas"), e.getServicios());
    }

    @Test void todosLosServiciosSeListanEnOrdenFijo() {
        Evento e = evento().conDetalle(null, null, null, true, true, true, true, null, null);
        assertEquals(List.of("Estacionamiento", "Locomoción colectiva", "Servicio de comidas", "Alojamiento"),
                e.getServicios());
    }

    @Test void actualizarDetalleCambiaDatosEditablesSinTocarSlugCreadorNiPublicado() {
        Evento e = evento();
        Usuario organizador = new Usuario("organizador", "org@gg.cl", "hash", "Organizador", java.util.Set.of(Rol.ORGANIZADOR));
        e.setCreador(organizador);
        e.setPublicado(false);
        LocalDateTime nuevaFecha = LocalDateTime.of(2026, 7, 20, 20, 0);

        e.actualizarDetalle("Nuevo Nombre", "Torneo", "Valorant", "Peru", "Arena Nueva", nuevaFecha,
                "Avanzada", "Nuevo resumen", "Nueva descripcion", "Calle Nueva 456", "Nuevos Organizadores",
                "Nuevos Expositores", false, true, false, true, "/media/nueva.png", "https://youtu.be/nuevo");

        assertEquals("pixel-santiago", e.getSlug());
        assertSame(organizador, e.getCreador());
        assertFalse(e.isPublicado());
        assertEquals("Nuevo Nombre", e.getNombre());
        assertEquals("Torneo", e.getCategoria());
        assertEquals("Valorant", e.getJuego());
        assertEquals("Peru", e.getPais());
        assertEquals("Arena Nueva", e.getLugar());
        assertEquals(nuevaFecha, e.getFechaInicio());
        assertEquals("Avanzada", e.getExperiencia());
        assertEquals("Nuevo resumen", e.getResumen());
        assertEquals("Nueva descripcion", e.getDescripcion());
        assertEquals("Calle Nueva 456", e.getDireccion());
        assertEquals("Nuevos Organizadores", e.getOrganizadores());
        assertEquals("Nuevos Expositores", e.getExpositores());
        assertEquals(List.of("Locomoción colectiva", "Alojamiento"), e.getServicios());
        assertEquals("/media/nueva.png", e.getImagenUrl());
        assertEquals("https://youtu.be/nuevo", e.getVideoUrl());
    }

    @Test void creadorYPublicacionSePuedenCambiar() {
        Evento e = evento();
        Usuario organizador = new Usuario("organizador", "org@gg.cl", "hash", "Organizador", java.util.Set.of(Rol.ORGANIZADOR));
        e.setCreador(organizador);
        e.setPublicado(false);
        assertEquals(organizador, e.getCreador());
        assertFalse(e.isPublicado());
    }
}
