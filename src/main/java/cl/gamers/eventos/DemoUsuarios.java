package cl.gamers.eventos;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Crea las cuentas de demostración documentadas en el README si aún no existen.
 * Se desactiva con la propiedad `app.demo.usuarios=false`.
 */
@Component
@ConditionalOnProperty(name = "app.demo.usuarios", havingValue = "true", matchIfMissing = true)
public class DemoUsuarios implements ApplicationRunner {

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    public DemoUsuarios(UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        crear("player", "player@ggcomunidad.cl", "pixel123", "Player Demo", Set.of(Rol.GAMER));
        crear("organizador", "organizador@ggcomunidad.cl", "arena123", "Organizador Demo",
                Set.of(Rol.GAMER, Rol.ORGANIZADOR));
        crear("invitado", "invitado@ggcomunidad.cl", "retro123", "Invitado Demo", Set.of(Rol.GAMER));
    }

    private void crear(String username, String email, String clave, String nombre, Set<Rol> roles) {
        if (usuarios.findByUsername(username).isPresent()) return;
        usuarios.save(new Usuario(username, email, encoder.encode(clave), nombre, roles));
    }
}
