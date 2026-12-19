package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Acceso a las marcas, sus secciones de publicación y los eventos en que participan. */
public interface MarcaRepositorio extends JpaRepository<Marca, Long> {

    List<Marca> findByEmpresaUsuarioUsernameOrderByIdAsc(String username);

    /** Marcas publicadas en una sección del sitio, para la portada o el panel. */
    @Query("SELECT DISTINCT m FROM Marca m WHERE :seccion MEMBER OF m.secciones ORDER BY m.id")
    List<Marca> buscarPorSeccion(@Param("seccion") SeccionSitio seccion);

    /** Marcas con la sección indicada que participan en un evento concreto. */
    @Query("SELECT DISTINCT m FROM Marca m JOIN m.eventos e WHERE e.id = :eventoId "
            + "AND :seccion MEMBER OF m.secciones ORDER BY m.id")
    List<Marca> buscarPorEventoYSeccion(@Param("eventoId") Long eventoId,
                                        @Param("seccion") SeccionSitio seccion);
}
