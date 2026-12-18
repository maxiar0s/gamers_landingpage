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

    @Test void creadorYPublicacionSePuedenCambiar() {
        Evento e = evento();
        Usuario organizador = new Usuario("organizador", "org@gg.cl", "hash", "Organizador", java.util.Set.of(Rol.ORGANIZADOR));
        e.setCreador(organizador);
        e.setPublicado(false);
        assertEquals(organizador, e.getCreador());
        assertFalse(e.isPublicado());
    }
}
