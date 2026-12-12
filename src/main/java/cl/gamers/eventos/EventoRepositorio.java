package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventoRepositorio extends JpaRepository<Evento, Long> {

    Optional<Evento> findBySlug(String slug);

    List<Evento> findTop2ByOrderByIdDesc();

    /** Filtros opcionales (null = sin filtro); cada patrón ya viene normalizado como "%texto%". */
    @Query("SELECT e FROM Evento e WHERE "
            + "(:q IS NULL OR LOWER(e.nombre) LIKE :q OR LOWER(e.resumen) LIKE :q) "
            + "AND (:categoria IS NULL OR LOWER(e.categoria) LIKE :categoria) "
            + "AND (:juego IS NULL OR LOWER(e.juego) LIKE :juego) "
            + "AND (:pais IS NULL OR LOWER(e.pais) LIKE :pais) "
            + "AND (:experiencia IS NULL OR LOWER(e.experiencia) LIKE :experiencia) "
            + "ORDER BY e.id")
    List<Evento> buscar(@Param("q") String q,
                        @Param("categoria") String categoria,
                        @Param("juego") String juego,
                        @Param("pais") String pais,
                        @Param("experiencia") String experiencia);

    /** Selección editorial fija; no representa métricas de visitas o popularidad real. */
    @Query("SELECT e FROM Evento e WHERE e.slug IN (:primero, :segundo) "
            + "ORDER BY CASE e.slug WHEN :primero THEN 0 WHEN :segundo THEN 1 ELSE 2 END")
    List<Evento> popularesMuestra(@Param("primero") String primero, @Param("segundo") String segundo);
}
