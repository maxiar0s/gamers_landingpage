package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoApiControllerTests {
    @Mock EventoCatalogo catalogo;
    @InjectMocks EventoApiController controller;

    private static Evento evento(String slug) {
        return new Evento(slug, "N", "C", "J", "Chile", "L", java.time.LocalDateTime.of(2025, 11, 15, 10, 0), "Familiar", "R", "D");
    }

    @Test void listadoDelegaLaBusquedaConTodosLosFiltros() {
        when(catalogo.buscar("pixel", "Festival", "Valorant", "Chile", "Familiar"))
                .thenReturn(List.of(evento("a")));
        List<Evento> resultado = controller.eventos("pixel", "Festival", "Valorant", "Chile", "Familiar");
        assertEquals("a", resultado.get(0).getSlug());
        verify(catalogo).buscar("pixel", "Festival", "Valorant", "Chile", "Familiar");
    }

    @Test void detalleDevuelveElEventoExistente() {
        when(catalogo.porSlug("a")).thenReturn(Optional.of(evento("a")));
        assertEquals("a", controller.detalle("a").getSlug());
    }

    @Test void detalleInexistenteLanza404() {
        when(catalogo.porSlug("no-existe")).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.detalle("no-existe"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
