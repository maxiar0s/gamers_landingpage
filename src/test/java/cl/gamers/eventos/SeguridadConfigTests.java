package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeguridadConfigTests {
    private final SeguridadConfig config = new SeguridadConfig();

    @Test void encoderEsBCryptYVerificaContrasenas() {
        PasswordEncoder encoder = config.passwordEncoder();
        String hash = encoder.encode("pixel123");
        assertTrue(hash.startsWith("$2"), "BCrypt genera hashes $2a/$2b");
        assertTrue(encoder.matches("pixel123", hash));
        assertFalse(encoder.matches("otra", hash));
    }

    @Test void existenLosTresUsuariosDemoConSusRolesYClavesCodificadas() {
        var servicio = config.users(config.passwordEncoder());
        var player = servicio.loadUserByUsername("player");
        var organizador = servicio.loadUserByUsername("organizador");
        var invitado = servicio.loadUserByUsername("invitado");
        assertTrue(player.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_GAMER")));
        assertTrue(organizador.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ORGANIZADOR")));
        assertTrue(invitado.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_GAMER")));
        assertNotEquals("pixel123", player.getPassword(), "La clave nunca se guarda en texto plano");
        assertTrue(config.passwordEncoder().matches("arena123", organizador.getPassword()));
        assertThrows(UsernameNotFoundException.class, () -> servicio.loadUserByUsername("nadie"));
    }

    @Test void authenticationManagerSeObtieneDeLaConfiguracion() throws Exception {
        AuthenticationConfiguration configuracion = mock(AuthenticationConfiguration.class);
        AuthenticationManager manager = mock(AuthenticationManager.class);
        when(configuracion.getAuthenticationManager()).thenReturn(manager);
        assertSame(manager, config.authenticationManager(configuracion));
    }

    @Test void filtroJwtSeCreaDeshabilitadoComoFiltroGlobal() {
        JwtServicio jwt = new JwtServicio("secreto-de-pruebas-con-al-menos-32-caracteres", 3_600_000);
        JwtFiltroAutenticacion filtro = config.jwtFiltro(jwt, config.users(config.passwordEncoder()));
        assertNotNull(filtro);
        var registro = config.jwtFiltroRegistro(filtro);
        assertFalse(registro.isEnabled(), "Solo corre dentro de la cadena API, no en todo el contenedor");
        assertSame(filtro, registro.getFilter());
    }

    @Test void entryPointApiResponde401Json() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        config.apiEntryPoint().commence(new MockHttpServletRequest(), response, null);
        assertEquals(401, response.getStatus());
        assertEquals("application/json", response.getContentType());
        assertTrue(response.getContentAsString().contains("No autorizado"));
    }
}
