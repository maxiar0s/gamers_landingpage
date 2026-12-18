package cl.gamers.eventos;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class JwtFiltroAutenticacionTests {
    private final JwtServicio jwt = new JwtServicio("secreto-de-pruebas-con-al-menos-32-caracteres", 3_600_000);
    private final UserDetailsService usuarios = new InMemoryUserDetailsManager(
            User.withUsername("player").password("{noop}pixel123").roles("GAMER").build(),
            User.withUsername("organizador").password("{noop}arena123").roles("GAMER", "ORGANIZADOR").build(),
            User.withUsername("invitado").password("{noop}retro123").roles("GAMER").build());
    private final JwtFiltroAutenticacion filtro = new JwtFiltroAutenticacion(jwt, usuarios);

    @AfterEach void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private void ejecutarConHeader(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader("Authorization", header);
        }
        AtomicBoolean cadenaInvocada = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> cadenaInvocada.set(true);
        filtro.doFilter(request, new MockHttpServletResponse(), chain);
        assertTrue(cadenaInvocada.get(), "La cadena siempre debe continuar");
    }

    private String tokenDe(String username, String... roles) {
        return jwt.generar(new UsernamePasswordAuthenticationToken(username, null,
                List.of(roles).stream().map(SimpleGrantedAuthority::new).toList()));
    }

    @Test void tokenValidoAutenticaAlUsuarioEnElContexto() throws Exception {
        ejecutarConHeader("Bearer " + tokenDe("organizador", "ROLE_GAMER", "ROLE_ORGANIZADOR"));
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("organizador", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ORGANIZADOR")));
    }

    @Test void sinHeaderNoAutenticaPeroContinuaLaCadena() throws Exception {
        ejecutarConHeader(null);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test void headerQueNoEsBearerNoAutentica() throws Exception {
        ejecutarConHeader("Basic player:pixel123");
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test void tokenInvalidoNoAutentica() throws Exception {
        ejecutarConHeader("Bearer token.falso.invalido");
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test void tokenDeUsuarioInexistenteNoAutentica() throws Exception {
        ejecutarConHeader("Bearer " + tokenDe("fantasma", "ROLE_GAMER"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
