package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventoRepositorio extends JpaRepository<Evento, Long> {

    Optional<Evento> findBySlug(String slug);

    /** Carga el evento con su creador inicializado para decidir la autorización sin LazyInitializationException. */
    @Query("SELECT e FROM Evento e LEFT JOIN FETCH e.creador WHERE e.slug = :slug")
    Optional<Evento> findBySlugConCreador(@Param("slug") String slug);

    List<Evento> findTop2ByOrderByIdDesc();

    List<Evento> findTop3ByPublicadoTrueAndFechaInicioAfterOrderByFechaInicioAsc(LocalDateTime ahora);

    /** Filtros opcionales (null = sin filtro); cada patrón ya viene normalizado como "%texto%". */
    @Query("SELECT e FROM Evento e WHERE "
            + "(:q IS NULL OR LOWER(e.nombre) LIKE :q OR LOWER(e.resumen) LIKE :q) "
            + "AND (:categoria IS NULL OR LOWER(e.categoria) LIKE :categoria) "
            + "AND (:juego IS NULL OR LOWER(e.juego) LIKE :juego) "
            + "AND (:pais IS NULL OR LOWER(e.pais) LIKE :pais) "
            + "AND (:experiencia IS NULL OR LOWER(e.experiencia) LIKE :experiencia) "
            + "AND (:desde IS NULL OR e.fechaInicio >= :desde) "
            + "AND (:hasta IS NULL OR e.fechaInicio <= :hasta) "
            + "ORDER BY e.id")
    List<Evento> buscar(@Param("q") String q,
                        @Param("categoria") String categoria,
                        @Param("juego") String juego,
                        @Param("pais") String pais,
                        @Param("experiencia") String experiencia,
                        @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta);

    /** Búsqueda sin filtro de fechas, para los llamadores que no lo necesitan. */
    default List<Evento> buscar(String q, String categoria, String juego, String pais, String experiencia) {
        return buscar(q, categoria, juego, pais, experiencia, null, null);
    }

    /** Selección editorial fija; no representa métricas de visitas o popularidad real. */
    @Query("SELECT e FROM Evento e WHERE e.slug IN (:primero, :segundo) "
            + "ORDER BY CASE e.slug WHEN :primero THEN 0 WHEN :segundo THEN 1 ELSE 2 END")
    List<Evento> popularesMuestra(@Param("primero") String primero, @Param("segundo") String segundo);
}
