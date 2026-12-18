package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioDetallesServicioTests {

    private final UsuarioRepositorio repositorio = mock(UsuarioRepositorio.class);
    private final UsuarioDetallesServicio servicio = new UsuarioDetallesServicio(repositorio);

    @Test void cargaElUsuarioConSusRolesComoAuthorities() {
        Usuario usuario = new Usuario("organizador", "org@gg.cl", "hash-bcrypt", "Organizador",
                Set.of(Rol.GAMER, Rol.ORGANIZADOR));
        when(repositorio.findByUsername("organizador")).thenReturn(Optional.of(usuario));

        UserDetails detalles = servicio.loadUserByUsername("organizador");

        assertEquals("organizador", detalles.getUsername());
        assertEquals("hash-bcrypt", detalles.getPassword());
        assertTrue(detalles.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_GAMER")));
        assertTrue(detalles.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ORGANIZADOR")));
        assertTrue(detalles.isEnabled());
    }

    @Test void unUsuarioDeshabilitadoNoPuedeAutenticarse() {
        Usuario usuario = new Usuario("bloqueado", "b@gg.cl", "hash", "Bloqueado", Set.of(Rol.GAMER));
        usuario.setEnabled(false);
        when(repositorio.findByUsername("bloqueado")).thenReturn(Optional.of(usuario));

        assertFalse(servicio.loadUserByUsername("bloqueado").isEnabled());
    }

    @Test void usuarioInexistenteLanzaUsernameNotFoundException() {
        when(repositorio.findByUsername("nadie")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> servicio.loadUserByUsername("nadie"));
    }
}
