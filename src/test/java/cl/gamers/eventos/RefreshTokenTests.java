package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenTests {
    @Test void unTokenNuevoNoEstaRevocadoYExponeSusDatos() {
        Usuario usuario = new Usuario("player", "player@gg.cl", "hash", "Player", Set.of(Rol.GAMER));
        LocalDateTime expira = LocalDateTime.now().plusDays(7);
        RefreshToken token = new RefreshToken("hash", usuario, "jti-1", "familia-1", expira);

        assertNull(token.getId());
        assertEquals("hash", token.getTokenHash());
        assertSame(usuario, token.getUsuario());
        assertEquals("jti-1", token.getJti());
        assertEquals("familia-1", token.getFamilia());
        assertEquals(expira, token.getExpira());
        assertFalse(token.isRevocado());
        assertNotNull(token.getCreado());

        token.revocar();
        assertTrue(token.isRevocado());
    }
}
