package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTests {
    @Mock AuthenticationManager authenticationManager;
    @Mock RefreshTokenServicio refreshTokens;
    @Mock UserDetailsService usuarios;
    private final JwtServicio jwt = new JwtServicio("secreto-de-pruebas-con-al-menos-32-caracteres", 3_600_000);

    private AuthController controller() {
        return new AuthController(authenticationManager, jwt, refreshTokens, usuarios);
    }

    @Test void loginValidoDevuelveTokenParseableConRolesYRefresh() {
        var autenticacion = new UsernamePasswordAuthenticationToken("organizador", null,
                List.of(new SimpleGrantedAuthority("ROLE_GAMER"), new SimpleGrantedAuthority("ROLE_ORGANIZADOR")));
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion);
        when(refreshTokens.emitir("organizador")).thenReturn("refresh-de-prueba");

        AuthController.LoginRespuesta respuesta =
                controller().login(new AuthController.LoginRequest("organizador", "arena123"));

        assertEquals("Bearer", respuesta.tokenType());
        assertEquals("organizador", respuesta.username());
        assertEquals(List.of("GAMER", "ORGANIZADOR"), respuesta.roles());
        assertEquals("refresh-de-prueba", respuesta.refreshToken());
        assertEquals("organizador", jwt.extraerUsername(respuesta.token()));
    }

    @Test void loginConRolSinPrefijoLoDevuelveTalCual() {
        var autenticacion = new UsernamePasswordAuthenticationToken("player", null,
                List.of(new SimpleGrantedAuthority("GAMER")));
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion);
        when(refreshTokens.emitir("player")).thenReturn("refresh-player");
        AuthController.LoginRespuesta respuesta =
                controller().login(new AuthController.LoginRequest("player", "pixel123"));
        assertEquals(List.of("GAMER"), respuesta.roles());
        assertEquals("refresh-player", respuesta.refreshToken());
    }

    @Test void loginConCredencialesMalasLanza401() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller().login(new AuthController.LoginRequest("player", "incorrecta")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(refreshTokens);
    }

    @Test void refreshValidoEmiteUnAccessNuevoYElRefreshRotado() {
        when(refreshTokens.rotar("refresh-viejo"))
                .thenReturn(new RefreshTokenServicio.Rotacion("organizador", "refresh-nuevo"));
        when(usuarios.loadUserByUsername("organizador")).thenReturn(
                User.withUsername("organizador").password("x").roles("GAMER", "ORGANIZADOR").build());

        AuthController.LoginRespuesta respuesta =
                controller().refresh(new AuthController.RefreshRequest("refresh-viejo"));

        assertEquals("Bearer", respuesta.tokenType());
        assertEquals("organizador", respuesta.username());
        assertEquals(List.of("GAMER", "ORGANIZADOR"), respuesta.roles());
        assertEquals("refresh-nuevo", respuesta.refreshToken());
        assertEquals("organizador", jwt.extraerUsername(respuesta.token()));
    }

    @Test void refreshInvalidoLanzaLaExcepcionDelServicioYElHandlerResponde401Json() {
        when(refreshTokens.rotar("refresh-malo"))
                .thenThrow(new RefreshTokenInvalidoException("reutilizado"));
        RefreshTokenInvalidoException ex = assertThrows(RefreshTokenInvalidoException.class,
                () -> controller().refresh(new AuthController.RefreshRequest("refresh-malo")));
        assertTrue(ex.getMessage().contains("reutilizado"));

        var respuesta = controller().refreshInvalido(ex);
        assertEquals(HttpStatus.UNAUTHORIZED, respuesta.getStatusCode());
        assertEquals("application/json", String.valueOf(respuesta.getHeaders().getContentType()));
        assertTrue(respuesta.getBody().get("error").contains("Refresh token"));
    }

    @Test void logoutRevocaLosRefreshDelUsuarioAutenticado() {
        var autenticacion = new UsernamePasswordAuthenticationToken("player", null, List.of());
        controller().logout(autenticacion);
        verify(refreshTokens).revocarTodosDelUsuario("player");
    }
}
