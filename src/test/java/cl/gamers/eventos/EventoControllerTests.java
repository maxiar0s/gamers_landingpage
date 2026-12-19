package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoControllerTests {
    @Mock EventoCatalogo catalogo;
    @Mock MarcaRepositorio marcas;
    @InjectMocks EventoController controller;

    private static Evento evento(String slug) {
        return new Evento(slug, "N", "C", "J", "Chile", "L", java.time.LocalDateTime.of(2025, 11, 15, 10, 0), "Familiar", "R", "D");
    }

    @Test void eventosExponeListasYFiltrosEnElModelo() {
        when(catalogo.buscar("pixel", "Festival", "", "", "", "", "")).thenReturn(List.of(evento("a")));
        when(catalogo.recientes()).thenReturn(List.of(evento("b")));
        when(catalogo.proximos(any())).thenReturn(List.of(evento("c")));
        when(catalogo.popularesMuestra()).thenReturn(List.of(evento("a")));
        Model model = new ExtendedModelMap();
        String vista = controller.eventos("pixel", "Festival", "", "", "", "", "", model);
        assertEquals("eventos", vista);
        assertEquals(1, ((List<?>) model.getAttribute("eventos")).size());
        assertEquals(1, ((List<?>) model.getAttribute("recientes")).size());
        assertEquals(1, ((List<?>) model.getAttribute("proximos")).size());
        assertEquals(1, ((List<?>) model.getAttribute("populares")).size());
        assertTrue(model.containsAttribute("marcasInicio"));
        assertEquals("pixel", model.getAttribute("q"));
        assertEquals("Festival", model.getAttribute("categoria"));
        assertEquals("", model.getAttribute("juego"));
    }

    @Test void detalleExponeElEventoExistente() {
        when(catalogo.porSlug("a")).thenReturn(Optional.of(evento("a")));
        Model model = new ExtendedModelMap();
        assertEquals("detalle", controller.detalle("a", model));
        assertEquals("a", ((Evento) model.getAttribute("evento")).getSlug());
        assertTrue(model.containsAttribute("marcasEvento"));
    }

    @Test void detalleInexistenteLanza404() {
        when(catalogo.porSlug("no-existe")).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.detalle("no-existe", new ExtendedModelMap()));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test void loginMuestraLaVistaDeLogin() {
        assertEquals("login", controller.login());
    }
}
