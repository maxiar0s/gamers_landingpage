package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DemoUsuariosTests {

    private final UsuarioRepositorio repositorio = mock(UsuarioRepositorio.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final DemoUsuarios demo = new DemoUsuarios(repositorio, encoder);

    @Test void creaLasTresCuentasDemoConClavesCodificadas() {
        when(repositorio.findByUsername(anyString())).thenReturn(Optional.empty());
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        demo.run(null);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorio, times(3)).save(captor.capture());
        List<Usuario> guardados = captor.getAllValues();
        Usuario player = guardados.stream().filter(u -> u.getUsername().equals("player")).findFirst().orElseThrow();
        Usuario organizador = guardados.stream().filter(u -> u.getUsername().equals("organizador")).findFirst().orElseThrow();
        assertTrue(encoder.matches("pixel123", player.getPassword()), "La clave se guarda codificada");
        assertNotEquals("pixel123", player.getPassword());
        assertEquals(Set.of(Rol.GAMER), player.getRoles());
        assertEquals(Set.of(Rol.GAMER, Rol.ORGANIZADOR), organizador.getRoles());
        assertTrue(encoder.matches("arena123", organizador.getPassword()));
    }

    @Test void noDuplicaCuentasQueYaExisten() {
        Usuario existente = new Usuario("player", "player@gg.cl", "hash", "Player", Set.of(Rol.GAMER));
        when(repositorio.findByUsername("player")).thenReturn(Optional.of(existente));
        when(repositorio.findByUsername("organizador")).thenReturn(Optional.empty());
        when(repositorio.findByUsername("invitado")).thenReturn(Optional.empty());
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        demo.run(null);

        verify(repositorio, times(2)).save(any(Usuario.class));
        verify(repositorio, never()).save(argThat(u -> u != null && u.getUsername().equals("player")));
    }
}
