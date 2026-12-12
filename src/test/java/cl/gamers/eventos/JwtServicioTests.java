package cl.gamers.eventos;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServicioTests {
    private static final String SECRETO = "secreto-de-pruebas-con-al-menos-32-caracteres";

    private static Authentication auth(String username, String... roles) {
        List<SimpleGrantedAuthority> authorities = List.of(roles).stream()
                .map(SimpleGrantedAuthority::new).toList();
        return new UsernamePasswordAuthenticationToken(username, null, authorities);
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

    @Test void elAlgoritmoDelHeaderEsSiempreHS256SinImportarElLargoDelSecreto() {
        // Con un secreto de 48+ bytes JJWT inferiría HS384 si no se fija el algoritmo.
        JwtServicio corto = new JwtServicio(SECRETO, 3_600_000);
        JwtServicio largo = new JwtServicio("gamers-eventos-dev-secret-no-usar-en-produccion", 3_600_000);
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

    @Test void secretoCortoEsRechazadoAlInstanciar() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new JwtServicio("corto", 3_600_000));
        assertTrue(ex.getMessage().contains("32"));
    }
}
