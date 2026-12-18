package cl.gamers.eventos;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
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

    public List<Evento> buscar(String q, String categoria, String juego, String pais, String experiencia,
                               String desde, String hasta) {
        return repositorio.buscar(patron(q), patron(categoria), patron(juego), patron(pais), patron(experiencia),
                inicioDelDia(desde), finDelDia(hasta));
    }

    public List<Evento> recientes() {
        return repositorio.findTop2ByOrderByIdDesc();
    }

    /** Próximos eventos a partir de `ahora`, del más cercano al más lejano. */
    public List<Evento> proximos(LocalDateTime ahora) {
        return repositorio.findTop3ByPublicadoTrueAndFechaInicioAfterOrderByFechaInicioAsc(ahora);
    }

    /** Selección editorial fija; no representa métricas de visitas o popularidad real. */
    public List<Evento> popularesMuestra() {
        return repositorio.popularesMuestra("pixel-santiago", "arena-cosplay");
    }

    public Optional<Evento> porSlug(String slug) {
        return repositorio.findBySlug(slug);
    }

    /** Lectura con el creador cargado por JOIN FETCH, apta para evaluar permisos de edición. */
    @Transactional(readOnly = true)
    public Optional<Evento> porSlugConCreador(String slug) {
        return repositorio.findBySlugConCreador(slug);
    }

    /** "2025-11-15" → 2025-11-15T00:00; texto vacío o inválido → null (sin filtro). */
    static LocalDateTime inicioDelDia(String fecha) {
        LocalDate dia = parsear(fecha);
        return dia == null ? null : dia.atStartOfDay();
    }

    /** "2025-11-15" → 2025-11-15T23:59:59.999999999; texto vacío o inválido → null (sin filtro). */
    static LocalDateTime finDelDia(String fecha) {
        LocalDate dia = parsear(fecha);
        return dia == null ? null : dia.atTime(LocalTime.MAX);
    }

    private static LocalDate parsear(String fecha) {
        if (fecha == null || fecha.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(fecha.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static String patron(String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return null;
        }
        return "%" + filtro.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
