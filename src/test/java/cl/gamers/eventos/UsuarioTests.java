package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioTests {

    @Test void elConstructorGuardaDatosYRoles() {
        Usuario usuario = new Usuario("player", "player@gg.cl", "hash", "Player Demo", Set.of(Rol.GAMER));
        assertEquals("player", usuario.getUsername());
        assertEquals("player@gg.cl", usuario.getEmail());
        assertEquals("hash", usuario.getPassword());
        assertEquals("Player Demo", usuario.getNombreCompleto());
        assertEquals(Set.of(Rol.GAMER), usuario.getRoles());
        assertTrue(usuario.isEnabled());
        assertTrue(usuario.isNotificacionesEmail(), "Las notificaciones por correo vienen activas");
        assertFalse(usuario.isNotificacionesPush());
        assertTrue(usuario.getJuegosInteres().isEmpty());
        assertNull(usuario.getAvatarUrl());
    }

    @Test void actualizarPerfilReemplazaJuegosYNotificacionesSinTocarCredenciales() {
        Usuario usuario = new Usuario("player", "player@gg.cl", "hash", "Player Demo", Set.of(Rol.GAMER));
        usuario.actualizarPerfil("Nuevo Nombre", "/avatars/nuevo.png", Set.of("Valorant", "Retro"), false, true);
        assertEquals("Nuevo Nombre", usuario.getNombreCompleto());
        assertEquals("/avatars/nuevo.png", usuario.getAvatarUrl());
        assertEquals(Set.of("Valorant", "Retro"), usuario.getJuegosInteres());
        assertFalse(usuario.isNotificacionesEmail());
        assertTrue(usuario.isNotificacionesPush());
        assertEquals("player", usuario.getUsername());
        assertEquals("hash", usuario.getPassword());
    }

    @Test void addRolNoDuplicaRoles() {
        Usuario usuario = new Usuario("org", "org@gg.cl", "hash", "Organizador", Set.of(Rol.GAMER));
        usuario.addRol(Rol.ORGANIZADOR);
        usuario.addRol(Rol.ORGANIZADOR);
        assertEquals(Set.of(Rol.GAMER, Rol.ORGANIZADOR), usuario.getRoles());
    }

    @Test void setEnabledControlaElAcceso() {
        Usuario usuario = new Usuario("player", "player@gg.cl", "hash", "Player", Set.of(Rol.GAMER));
        usuario.setEnabled(false);
        assertFalse(usuario.isEnabled());
    }

    @Test void cadaRolExponeSuAuthority() {
        assertEquals("ROLE_GAMER", Rol.GAMER.authority());
        assertEquals("ROLE_ORGANIZADOR", Rol.ORGANIZADOR.authority());
        assertEquals("ROLE_EMPRESA", Rol.EMPRESA.authority());
        assertEquals("ROLE_ADMIN", Rol.ADMIN.authority());
    }
}
