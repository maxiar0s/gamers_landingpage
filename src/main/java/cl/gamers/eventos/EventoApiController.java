package cl.gamers.eventos;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** API REST pública de listado/búsqueda; el detalle por slug queda protegido (ver SeguridadConfig). */
@RestController
public class EventoApiController {
    private final EventoCatalogo catalogo;

    public EventoApiController(EventoCatalogo catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/api/eventos")
    public List<Evento> eventos(@RequestParam(required = false, defaultValue = "") String q,
                                @RequestParam(required = false, defaultValue = "") String categoria,
                                @RequestParam(required = false, defaultValue = "") String juego,
                                @RequestParam(required = false, defaultValue = "") String pais,
                                @RequestParam(required = false, defaultValue = "") String experiencia) {
        return catalogo.buscar(q, categoria, juego, pais, experiencia);
    }

    @GetMapping("/api/eventos/{slug}")
    public Evento detalle(@PathVariable String slug) {
        return catalogo.porSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }
}
