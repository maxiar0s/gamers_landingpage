package cl.gamers.eventos;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServicioTests {
    private static final String SECRETO = "secreto-de-pruebas-con-al-menos-32-caracteres";

    private static Authentication auth(String username, String... roles) {
        List<SimpleGrantedAuthority> authorities = List.of(roles).stream()
                .map(SimpleGrantedAuthority::new).toList();
        return new UsernamePasswordAuthenticationToken(username, null, authorities);
    }

    private static String firmar(String issuer, String audience, String jti) {
        var builder = Jwts.builder()
                .issuer(issuer)
                .audience().add(audience).and()
                .subject("player")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000));
        if (jti != null) {
            builder.id(jti);
        }
        return builder.signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
    }

    @Test void generaUnJwtFirmadoConSubjectRolesYExpiracion() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        String token = jwt.generar(auth("organizador", "ROLE_GAMER", "ROLE_ORGANIZADOR"));
        assertEquals(3, token.split("\\.").length);
        var claims = jwt.extraerClaims(token);
        assertEquals("organizador", claims.getSubject());
        assertEquals(List.of("GAMER", "ORGANIZADOR"), claims.get("roles", List.class));
        assertTrue(claims.getExpiration().after(new java.util.Date()), "La expiración debe ser futura");
        assertEquals("organizador", jwt.extraerUsername(token));
    }

    @Test void generaAccessTokenConJtiEmisorAudienciaYExpiracionDeQuinceMinutos() {
        JwtServicio jwt = new JwtServicio(SECRETO, 900_000);
        Claims claims = jwt.extraerClaims(jwt.generar(auth("player", "ROLE_GAMER")));

        assertNotNull(claims.getId());
        assertFalse(claims.getId().isBlank(), "jti identifica el token");
        assertEquals(JwtServicio.EMISOR, claims.getIssuer());
        assertEquals("gg-comunidad", claims.getIssuer());
        assertTrue(claims.getAudience().contains(JwtServicio.AUDIENCIA));
        assertTrue(claims.getAudience().contains("gg-comunidad-api"));
        assertEquals(900_000L, claims.getExpiration().getTime() - claims.getIssuedAt().getTime());
    }

    @Test void elAlgoritmoDelHeaderEsSiempreHS256SinImportarElLargoDelSecreto() {
        // Con un secreto de 48+ bytes JJWT inferiría HS384 si no se fija el algoritmo.
        JwtServicio corto = new JwtServicio(SECRETO, 3_600_000);
        JwtServicio largo = new JwtServicio("x".repeat(48), 3_600_000);
        for (JwtServicio servicio : List.of(corto, largo)) {
            String token = servicio.generar(auth("player", "ROLE_GAMER"));
            String header = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[0]),
                    java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(header.contains("\"alg\":\"HS256\""), header);
            assertEquals("player", servicio.extraerUsername(token), "El token debe validar con su mismo servicio");
        }
    }

    @Test void rolSinPrefijoRoleSeConservaTalCual() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        String token = jwt.generar(auth("player", "GAMER"));
        assertEquals(List.of("GAMER"), jwt.extraerClaims(token).get("roles", List.class));
    }

    @Test void tokenConFirmaManipuladaEsRechazado() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        String token = jwt.generar(auth("player", "ROLE_GAMER"));
        String manipulado = token.substring(0, token.length() - 2) + "ab";
        assertThrows(JwtException.class, () -> jwt.extraerClaims(manipulado));
    }

    @Test void tokenFirmadoConOtroSecretoEsRechazado() {
        JwtServicio emisor = new JwtServicio(SECRETO, 3_600_000);
        JwtServicio otro = new JwtServicio("otro-secreto-de-pruebas-tambien-largo-32+", 3_600_000);
        String token = emisor.generar(auth("player", "ROLE_GAMER"));
        assertThrows(JwtException.class, () -> otro.extraerClaims(token));
    }

    @Test void tokenExpiradoEsRechazado() {
        JwtServicio jwt = new JwtServicio(SECRETO, -1_000);
        String token = jwt.generar(auth("player", "ROLE_GAMER"));
        assertThrows(JwtException.class, () -> jwt.extraerClaims(token));
    }

    @Test void tokenMalFormadoEsRechazado() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        assertThrows(JwtException.class, () -> jwt.extraerClaims("esto-no-es-un-jwt"));
        // jjwt rechaza el token vacío con IllegalArgumentException (también RuntimeException).
        assertThrows(IllegalArgumentException.class, () -> jwt.extraerClaims(""));
    }

    @Test void tokenSinJtiEsRechazado() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        String sinJti = firmar(JwtServicio.EMISOR, JwtServicio.AUDIENCIA, null);
        assertThrows(JwtException.class, () -> jwt.extraerClaims(sinJti));
    }

    @Test void tokenConEmisorOAudienciaIncorrectosEsRechazado() {
        JwtServicio jwt = new JwtServicio(SECRETO, 3_600_000);
        String otroEmisor = firmar("otro-emisor", JwtServicio.AUDIENCIA, "jti-1");
        String otraAudiencia = firmar(JwtServicio.EMISOR, "otra-api", "jti-2");
        assertThrows(JwtException.class, () -> jwt.extraerClaims(otroEmisor));
        assertThrows(JwtException.class, () -> jwt.extraerClaims(otraAudiencia));
        assertEquals("player", jwt.extraerUsername(firmar(JwtServicio.EMISOR, JwtServicio.AUDIENCIA, "jti-3")));
    }

    @Test void secretoCortoEsRechazadoAlInstanciar() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new JwtServicio("corto", 3_600_000));
        assertTrue(ex.getMessage().contains("32"));
    }
}
