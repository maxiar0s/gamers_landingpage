package cl.gamers.eventos;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/** Emite y valida JWT HS256 firmados; el secreto viene de la configuración (JWT_SECRET). */
@Service
public class JwtServicio {
    private final SecretKey clave;
    private final long expiracionMs;

    public JwtServicio(@Value("${app.jwt.secret}") String secreto,
                       @Value("${app.jwt.expiration-ms}") long expiracionMs) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("app.jwt.secret debe tener al menos 32 caracteres (256 bits para HS256)");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.expiracionMs = expiracionMs;
    }

    public String generar(Authentication autenticacion) {
        Date ahora = new Date();
        List<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(rol -> rol.startsWith("ROLE_") ? rol.substring("ROLE_".length()) : rol)
                .toList();
        return Jwts.builder()
                .subject(autenticacion.getName())
                .claim("roles", roles)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Lanza JwtException si la firma no calza, el token está mal formado o expiró. */
    public Claims extraerClaims(String token) {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }

    public String extraerUsername(String token) {
        return extraerClaims(token).getSubject();
    }
}
