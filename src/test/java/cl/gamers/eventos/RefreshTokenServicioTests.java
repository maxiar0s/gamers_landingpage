package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServicioTests {
    private static final long SIETE_DIAS_MS = 7L * 24 * 60 * 60 * 1000;

    @Mock RefreshTokenRepositorio repositorio;
    @Mock UsuarioRepositorio usuarios;

    private final Usuario usuario = new Usuario("player", "player@gg.cl", "hash", "Player", Set.of(Rol.GAMER));

    private RefreshTokenServicio servicio() {
        return new RefreshTokenServicio(repositorio, usuarios, SIETE_DIAS_MS);
    }

    @Test void emitirGuardaSoloElHashSHA256ConFamiliaYVigenciaLarga() {
        when(usuarios.findByUsername("player")).thenReturn(Optional.of(usuario));

        String token = servicio().emitir("player");

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertNotEquals(token, RefreshTokenServicio.hashToken(token));
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repositorio).save(captor.capture());
        RefreshToken guardado = captor.getValue();
        assertEquals(RefreshTokenServicio.hashToken(token), guardado.getTokenHash());
        assertEquals(64, guardado.getTokenHash().length());
        assertFalse(guardado.isRevocado());
        assertEquals("player", guardado.getUsuario().getUsername());
        assertNotNull(guardado.getJti());
        assertNotNull(guardado.getFamilia());
        assertTrue(guardado.getExpira().isAfter(LocalDateTime.now().plusDays(6)));
    }

    @Test void emitirParaUsuarioInexistenteFalla() {
        when(usuarios.findByUsername("fantasma")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> servicio().emitir("fantasma"));
        verifyNoInteractions(repositorio);
    }

    @Test void rotarTokenVigenteLoRevocaYEmiteOtroDeLaMismaFamilia() {
        String viejo = "refresh-viejo";
        RefreshToken existente = new RefreshToken(RefreshTokenServicio.hashToken(viejo), usuario,
                "jti-1", "familia-1", LocalDateTime.now().plusDays(1));
        when(repositorio.findByTokenHash(RefreshTokenServicio.hashToken(viejo))).thenReturn(Optional.of(existente));

        RefreshTokenServicio.Rotacion rotacion = servicio().rotar(viejo);

        assertEquals("player", rotacion.username());
        assertNotEquals(viejo, rotacion.refreshToken());
        assertTrue(existente.isRevocado());
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repositorio, times(2)).save(captor.capture());
        RefreshToken nuevo = captor.getAllValues().get(1);
        assertEquals(RefreshTokenServicio.hashToken(rotacion.refreshToken()), nuevo.getTokenHash());
        assertEquals("familia-1", nuevo.getFamilia());
        assertFalse(nuevo.isRevocado());
    }

    @Test void reusoDeTokenRevocadoRevocaTodaLaFamilia() {
        String viejo = "refresh-reusado";
        RefreshToken revocado = new RefreshToken(RefreshTokenServicio.hashToken(viejo), usuario,
                "jti-1", "familia-1", LocalDateTime.now().plusDays(1));
        revocado.revocar();
        RefreshToken hermano = new RefreshToken(RefreshTokenServicio.hashToken("hermano"), usuario,
                "jti-2", "familia-1", LocalDateTime.now().plusDays(1));
        when(repositorio.findByTokenHash(RefreshTokenServicio.hashToken(viejo))).thenReturn(Optional.of(revocado));
        when(repositorio.findByFamilia("familia-1")).thenReturn(List.of(revocado, hermano));

        RefreshTokenInvalidoException ex = assertThrows(RefreshTokenInvalidoException.class,
                () -> servicio().rotar(viejo));

        assertTrue(ex.getMessage().toLowerCase().contains("revocado"));
        assertTrue(revocado.isRevocado());
        assertTrue(hermano.isRevocado(), "El hermano activo de la familia también se revoca");
        verify(repositorio).saveAll(List.of(revocado, hermano));
        verify(repositorio, never()).save(any());
    }

    @Test void tokenExpiradoEsRechazadoSinEmitirNiRevocar() {
        String viejo = "refresh-expirado";
        RefreshToken expirado = new RefreshToken(RefreshTokenServicio.hashToken(viejo), usuario,
                "jti-1", "familia-1", LocalDateTime.now().minusMinutes(1));
        when(repositorio.findByTokenHash(RefreshTokenServicio.hashToken(viejo))).thenReturn(Optional.of(expirado));

        assertThrows(RefreshTokenInvalidoException.class, () -> servicio().rotar(viejo));

        assertFalse(expirado.isRevocado());
        verify(repositorio, never()).save(any());
        verify(repositorio, never()).saveAll(any());
    }

    @Test void tokenInexistenteEsRechazado() {
        when(repositorio.findByTokenHash(RefreshTokenServicio.hashToken("no-existe"))).thenReturn(Optional.empty());
        assertThrows(RefreshTokenInvalidoException.class, () -> servicio().rotar("no-existe"));
        verify(repositorio, never()).save(any());
    }

    @Test void tokenVacioOInvalidoEsRechazadoAntesDeConsultar() {
        RefreshTokenServicio servicio = servicio();
        assertThrows(RefreshTokenInvalidoException.class, () -> servicio.rotar(null));
        assertThrows(RefreshTokenInvalidoException.class, () -> servicio.rotar("  "));
        verifyNoInteractions(repositorio);
    }

    @Test void logoutRevocaTodosLosRefreshActivosDelUsuario() {
        RefreshToken primero = new RefreshToken("hash-1", usuario, "jti-1", "f1", LocalDateTime.now().plusDays(1));
        RefreshToken segundo = new RefreshToken("hash-2", usuario, "jti-2", "f2", LocalDateTime.now().plusDays(1));
        when(repositorio.findByUsuarioUsernameAndRevocadoFalse("player")).thenReturn(List.of(primero, segundo));

        servicio().revocarTodosDelUsuario("player");

        assertTrue(primero.isRevocado());
        assertTrue(segundo.isRevocado());
        verify(repositorio).saveAll(List.of(primero, segundo));
    }

    @Test void hashTokenEsSHA256HexDeterminista() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                RefreshTokenServicio.hashToken("abc"));
    }
}
