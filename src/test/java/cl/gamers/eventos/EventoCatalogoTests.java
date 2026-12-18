package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoCatalogoTests {
    @Mock EventoRepositorio repo;
    @InjectMocks EventoCatalogo catalogo;

    private static Evento evento(String slug) {
        return new Evento(slug, "N", "C", "J", "Chile", "L", java.time.LocalDateTime.of(2025, 11, 15, 10, 0), "Familiar", "R", "D");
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

    @Test void proximosDelegaConElInstanteRecibido() {
        LocalDateTime ahora = LocalDateTime.of(2025, 11, 1, 0, 0);
        when(repo.findTop3ByPublicadoTrueAndFechaInicioAfterOrderByFechaInicioAsc(ahora))
                .thenReturn(List.of(evento("a")));
        assertEquals(1, catalogo.proximos(ahora).size());
    }

    @Test void buscarConFechasConvierteLosDiasAlRangoCompleto() {
        when(repo.buscar(null, null, null, null, null,
                LocalDateTime.of(2025, 11, 1, 0, 0), LocalDateTime.of(2025, 11, 30, 23, 59, 59, 999_999_999)))
                .thenReturn(List.of(evento("a")));
        assertEquals(1, catalogo.buscar("", "", "", "", "", "2025-11-01", "2025-11-30").size());
    }

    @Test void unaFechaVaciaOInvalidaNoFiltra() {
        assertNull(EventoCatalogo.inicioDelDia(null));
        assertNull(EventoCatalogo.inicioDelDia("   "));
        assertNull(EventoCatalogo.inicioDelDia("no-es-fecha"));
        assertNull(EventoCatalogo.finDelDia("2025-13-40"));
        assertEquals(LocalDateTime.of(2025, 11, 1, 0, 0), EventoCatalogo.inicioDelDia("2025-11-01"));
        assertEquals(LocalDateTime.of(2025, 11, 1, 23, 59, 59, 999_999_999), EventoCatalogo.finDelDia(" 2025-11-01 "));
    }

    @Test void porSlugConCreadorDelegaEnLaConsultaConJoinFetch() {
        when(repo.findBySlugConCreador("a")).thenReturn(Optional.of(evento("a")));
        when(repo.findBySlugConCreador("no-existe")).thenReturn(Optional.empty());
        assertEquals("a", catalogo.porSlugConCreador("a").orElseThrow().getSlug());
        assertTrue(catalogo.porSlugConCreador("no-existe").isEmpty());
    }

    @Test void porSlugDevuelveElEventoOCualquieraVacio() {
        when(repo.findBySlug("a")).thenReturn(Optional.of(evento("a")));
        when(repo.findBySlug("no-existe")).thenReturn(Optional.empty());
        assertEquals("a", catalogo.porSlug("a").orElseThrow().getSlug());
        assertTrue(catalogo.porSlug("no-existe").isEmpty());
    }
}
