package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del repositorio JPA contra la BD H2 real (misma tabla que MySQL en producción). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EventoRepositorioTests {
    @Autowired EventoRepositorio repo;

    private Evento guardar(String slug, String nombre, String categoria, String juego, String pais, String experiencia) {
        return repo.save(new Evento(slug, nombre, categoria, juego, pais, "Lugar", "Fecha",
                experiencia, "Resumen de " + slug, "Descripción"));
    }

    @Test void buscarSinFiltrosDevuelveTodoOrdenadoPorId() {
        guardar("repo-todo-1", "Zebra Gamer", "Comunidad", "Retro", "Chile", "Familiar");
        guardar("repo-todo-2", "Alpha Gamer", "Comunidad", "Retro", "Chile", "Familiar");
        List<Evento> resultado = repo.buscar(null, null, null, null, null);
        List<String> slugs = resultado.stream().map(Evento::getSlug).toList();
        assertTrue(slugs.indexOf("repo-todo-1") < slugs.indexOf("repo-todo-2"), "Orden por id ascendente");
        assertTrue(slugs.contains("pixel-santiago"), "También están los datos de data.sql");
    }

    @Test void buscarCombinaFiltrosYNoDevuelveCoincidenciasParciales() {
        guardar("repo-combo-1", "Combo Gamer Unico", "Festival", "Valorant", "Peru", "Avanzada");
        guardar("repo-combo-2", "Combo Gamer Otro", "Festival", "Valorant", "Chile", "Avanzada");
        List<Evento> resultado = repo.buscar("%combo gamer unico%", "%festival%", "%valorant%", "%peru%", "%avanzada%");
        assertEquals(List.of("repo-combo-1"), resultado.stream().map(Evento::getSlug).toList());
    }

    @Test void buscarPorTextoLibreRevisaNombreYResumenSinDistincionDeMayusculas() {
        guardar("repo-texto", "SinCoincidencia", "Comunidad", "Retro", "Chile", "Familiar");
        List<Evento> porResumen = repo.buscar("%resumen de repo-texto%", null, null, null, null);
        assertEquals(List.of("repo-texto"), porResumen.stream().map(Evento::getSlug).toList());
    }

    @Test void recientesDevuelveLosUltimosDosPorIdDescendente() {
        guardar("repo-reciente-1", "Reciente Uno", "Comunidad", "Retro", "Chile", "Familiar");
        guardar("repo-reciente-2", "Reciente Dos", "Comunidad", "Retro", "Chile", "Familiar");
        List<Evento> recientes = repo.findTop2ByOrderByIdDesc();
        assertEquals(List.of("repo-reciente-2", "repo-reciente-1"),
                recientes.stream().map(Evento::getSlug).toList());
    }

    @Test void popularesMuestraRespetaElOrdenEditorialFijo() {
        List<Evento> populares = repo.popularesMuestra("pixel-santiago", "arena-cosplay");
        assertEquals(List.of("pixel-santiago", "arena-cosplay"),
                populares.stream().map(Evento::getSlug).toList());
    }

    @Test void findBySlugEncuentraExistenteYDevuelveVacioSiNoExiste() {
        assertTrue(repo.findBySlug("pixel-santiago").isPresent());
        assertEquals("Festival Pixel Santiago", repo.findBySlug("pixel-santiago").orElseThrow().getNombre());
        assertTrue(repo.findBySlug("no-existe-xyz").isEmpty());
    }

    @Test void savePersisteYAsignarIdAutogenerado() {
        Evento guardado = guardar("repo-persistido", "Persistido", "Torneo", "Minecraft", "Chile", "Principiante");
        assertNotNull(guardado.getId());
        assertEquals("repo-persistido", repo.findById(guardado.getId()).orElseThrow().getSlug());
    }
}
