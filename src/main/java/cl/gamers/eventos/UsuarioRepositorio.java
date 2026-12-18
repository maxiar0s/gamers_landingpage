package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a los usuarios registrados (`usuarios` y sus tablas de roles y juegos). */
public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
