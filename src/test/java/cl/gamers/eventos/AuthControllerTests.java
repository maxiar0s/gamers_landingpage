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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTests {
    @Mock AuthenticationManager authenticationManager;
    private final JwtServicio jwt = new JwtServicio("secreto-de-pruebas-con-al-menos-32-caracteres", 3_600_000);

    private AuthController controller() {
        return new AuthController(authenticationManager, jwt);
    }

    @Test void loginValidoDevuelveTokenParseableConRoles() {
        var autenticacion = new UsernamePasswordAuthenticationToken("organizador", null,
                List.of(new SimpleGrantedAuthority("ROLE_GAMER"), new SimpleGrantedAuthority("ROLE_ORGANIZADOR")));
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion);

        AuthController.LoginRespuesta respuesta =
                controller().login(new AuthController.LoginRequest("organizador", "arena123"));

        assertEquals("Bearer", respuesta.tokenType());
        assertEquals("organizador", respuesta.username());
        assertEquals(List.of("GAMER", "ORGANIZADOR"), respuesta.roles());
        assertEquals("organizador", jwt.extraerUsername(respuesta.token()));
    }

    @Test void loginConRolSinPrefijoLoDevuelveTalCual() {
        var autenticacion = new UsernamePasswordAuthenticationToken("player", null,
                List.of(new SimpleGrantedAuthority("GAMER")));
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion);
        AuthController.LoginRespuesta respuesta =
                controller().login(new AuthController.LoginRequest("player", "pixel123"));
        assertEquals(List.of("GAMER"), respuesta.roles());
    }

    @Test void loginConCredencialesMalasLanza401() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller().login(new AuthController.LoginRequest("player", "incorrecta")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
