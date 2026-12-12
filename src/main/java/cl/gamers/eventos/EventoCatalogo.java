package cl.gamers.eventos;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class EventoCatalogo {
    private final EventoRepositorio repositorio;

    public EventoCatalogo(EventoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public List<Evento> buscar(String q, String categoria, String juego, String pais, String experiencia) {
        return repositorio.buscar(patron(q), patron(categoria), patron(juego), patron(pais), patron(experiencia));
    }

    public List<Evento> recientes() {
        return repositorio.findTop2ByOrderByIdDesc();
    }

    /** Selección editorial fija; no representa métricas de visitas o popularidad real. */
    public List<Evento> popularesMuestra() {
        return repositorio.popularesMuestra("pixel-santiago", "arena-cosplay");
    }

    public Optional<Evento> porSlug(String slug) {
        return repositorio.findBySlug(slug);
    }

    static String patron(String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return null;
        }
        return "%" + filtro.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
