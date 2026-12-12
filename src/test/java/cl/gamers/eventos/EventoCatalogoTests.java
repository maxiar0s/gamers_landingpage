package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoCatalogoTests {
    @Mock EventoRepositorio repo;
    @InjectMocks EventoCatalogo catalogo;

    private static Evento evento(String slug) {
        return new Evento(slug, "N", "C", "J", "Chile", "L", "F", "Familiar", "R", "D");
    }

    @Test void buscarNormalizaFiltrosAntesDeConsultar() {
        when(repo.buscar("%pixel%", null, null, "%chile%", null)).thenReturn(List.of(evento("a")));
        List<Evento> resultado = catalogo.buscar("  PIXEL ", "", null, " Chile", "   ");
        assertEquals(1, resultado.size());
        verify(repo).buscar("%pixel%", null, null, "%chile%", null);
    }

    @Test void patronConvierteNulosYBlancosEnNullYTextoEnContains() {
        assertNull(EventoCatalogo.patron(null));
        assertNull(EventoCatalogo.patron("   "));
        assertEquals("%valorant%", EventoCatalogo.patron(" Valorant "));
    }

    @Test void recientesYPopularesDeleganEnElRepositorio() {
        when(repo.findTop2ByOrderByIdDesc()).thenReturn(List.of(evento("b"), evento("a")));
        when(repo.popularesMuestra("pixel-santiago", "arena-cosplay"))
                .thenReturn(List.of(evento("pixel-santiago")));
        assertEquals("b", catalogo.recientes().get(0).getSlug());
        assertEquals("pixel-santiago", catalogo.popularesMuestra().get(0).getSlug());
    }

    @Test void porSlugDevuelveElEventoOCualquieraVacio() {
        when(repo.findBySlug("a")).thenReturn(Optional.of(evento("a")));
        when(repo.findBySlug("no-existe")).thenReturn(Optional.empty());
        assertEquals("a", catalogo.porSlug("a").orElseThrow().getSlug());
        assertTrue(catalogo.porSlug("no-existe").isEmpty());
    }
}
