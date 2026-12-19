package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Acceso a los refresh tokens hasheados de `refresh_tokens`. */
public interface RefreshTokenRepositorio extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    List<RefreshToken> findByFamilia(String familia);
    List<RefreshToken> findByUsuarioUsernameAndRevocadoFalse(String username);
}
