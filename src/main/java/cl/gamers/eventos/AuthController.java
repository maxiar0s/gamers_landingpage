package cl.gamers.eventos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtServicio jwt;
    private final RefreshTokenServicio refreshTokens;
    private final UserDetailsService usuarios;

    public AuthController(AuthenticationManager authenticationManager, JwtServicio jwt,
                          RefreshTokenServicio refreshTokens, UserDetailsService usuarios) {
        this.authenticationManager = authenticationManager;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.usuarios = usuarios;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) { }

    public record LoginRespuesta(String token, String tokenType, String username, List<String> roles,
                                 String refreshToken) { }

    public record RefreshRequest(@NotBlank String refreshToken) { }

    @PostMapping("/api/login")
    public LoginRespuesta login(@Valid @RequestBody LoginRequest request) {
        Authentication autenticacion;
        try {
            autenticacion = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }
        return respuesta(autenticacion, refreshTokens.emitir(autenticacion.getName()));
    }

    @PostMapping("/api/refresh")
    public LoginRespuesta refresh(@Valid @RequestBody RefreshRequest request) {
        RefreshTokenServicio.Rotacion rotacion = refreshTokens.rotar(request.refreshToken());
        UserDetails detalles = usuarios.loadUserByUsername(rotacion.username());
        var autenticacion = new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities());
        return respuesta(autenticacion, rotacion.refreshToken());
    }

    @ExceptionHandler(RefreshTokenInvalidoException.class)
    public ResponseEntity<Map<String, String>> refreshInvalido(RefreshTokenInvalidoException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", "Refresh token inválido"));
    }

    @PostMapping("/api/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication autenticacion) {
        refreshTokens.revocarTodosDelUsuario(autenticacion.getName());
    }

    private LoginRespuesta respuesta(Authentication autenticacion, String refreshToken) {
        List<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(rol -> rol.startsWith("ROLE_") ? rol.substring("ROLE_".length()) : rol)
                .toList();
        return new LoginRespuesta(jwt.generar(autenticacion), "Bearer", autenticacion.getName(), roles, refreshToken);
    }
}
