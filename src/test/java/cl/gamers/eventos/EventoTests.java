package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventoTests {
    @Test void constructorYGettersExponenTodosLosCampos() {
        Evento e = new Evento("pixel-santiago", "Festival Pixel", "Festival", "Videojuegos", "Chile",
                "Centro Cultural GAM", "15 de noviembre", "Familiar", "Resumen", "Descripción");
        assertNull(e.getId(), "El id lo asigna la BD al persistir");
        assertEquals("pixel-santiago", e.getSlug());
        assertEquals("Festival Pixel", e.getNombre());
        assertEquals("Festival", e.getCategoria());
        assertEquals("Videojuegos", e.getJuego());
        assertEquals("Chile", e.getPais());
        assertEquals("Centro Cultural GAM", e.getLugar());
        assertEquals("15 de noviembre", e.getFecha());
        assertEquals("Familiar", e.getExperiencia());
        assertEquals("Resumen", e.getResumen());
        assertEquals("Descripción", e.getDescripcion());
    }
}
