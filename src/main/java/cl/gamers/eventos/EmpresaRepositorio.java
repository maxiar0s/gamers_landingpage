package cl.gamers.eventos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a las empresas registradas y su usuario dueño. */
public interface EmpresaRepositorio extends JpaRepository<Empresa, Long> {
    Optional<Empresa> findByUsuarioUsername(String username);
}
