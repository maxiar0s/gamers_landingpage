package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del repositorio de usuarios contra la BD H2 real (mismas tablas que MySQL). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:usuarios-repo;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class UsuarioRepositorioTests {

    @Autowired UsuarioRepositorio repo;
    @Autowired TestEntityManager em;

    private Usuario guardar(String username, String email) {
        return repo.save(new Usuario(username, email, "hash", "Nombre " + username, Set.of(Rol.GAMER)));
    }

    @Test void persisteRolesYJuegosYLosRecuperaDesdeLaBase() {
        Usuario usuario = new Usuario("jugador-uno", "uno@gg.cl", "hash", "Jugador Uno",
                Set.of(Rol.GAMER, Rol.ORGANIZADOR));
        usuario.actualizarPerfil("Jugador Uno", "/avatars/uno.png", Set.of("Valorant", "Retro"), false, true);
        repo.save(usuario);
        em.flush();
        em.clear();

        Usuario recuperado = repo.findByUsername("jugador-uno").orElseThrow();
        assertEquals("uno@gg.cl", recuperado.getEmail());
        assertEquals(Set.of(Rol.GAMER, Rol.ORGANIZADOR), recuperado.getRoles());
        assertEquals(Set.of("Valorant", "Retro"), recuperado.getJuegosInteres());
        assertEquals("/avatars/uno.png", recuperado.getAvatarUrl());
        assertFalse(recuperado.isNotificacionesEmail());
        assertTrue(recuperado.isNotificacionesPush());
    }

    @Test void findByUsernameDevuelveVacioSiNoExiste() {
        assertTrue(repo.findByUsername("nadie").isEmpty());
    }

    @Test void existsByUsernameYEmailDistinguenRegistradosDeLibres() {
        guardar("jugador-dos", "dos@gg.cl");
        assertTrue(repo.existsByUsername("jugador-dos"));
        assertTrue(repo.existsByEmail("dos@gg.cl"));
        assertFalse(repo.existsByUsername("jugador-tres"));
        assertFalse(repo.existsByEmail("tres@gg.cl"));
    }

    @Test void usernameYEmailNoSeRepiten() {
        guardar("jugador-cuatro", "cuatro@gg.cl");
        em.flush();
        assertThrows(DataIntegrityViolationException.class, () -> {
            guardar("jugador-cuatro", "otro@gg.cl");
            em.flush();
        });
    }
}
