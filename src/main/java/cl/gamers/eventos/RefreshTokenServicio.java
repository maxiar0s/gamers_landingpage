package cl.gamers.eventos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Emite, rota y revoca refresh tokens opacos de vida larga.
 * Solo persiste el SHA-256 del token; un refresh revocado presentado de nuevo indica robo
 * y revoca toda su familia.
 */
@Service
public class RefreshTokenServicio {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();

    private final RefreshTokenRepositorio repositorio;
    private final UsuarioRepositorio usuarios;
    private final long duracionMs;

    public RefreshTokenServicio(RefreshTokenRepositorio repositorio, UsuarioRepositorio usuarios,
                                @Value("${app.jwt.refresh-expiration-ms:604800000}") long duracionMs) {
        this.repositorio = repositorio;
        this.usuarios = usuarios;
        this.duracionMs = duracionMs;
    }

    /** Resultado de una rotación válida: dueño del token y nuevo refresh emitido. */
    public record Rotacion(String username, String refreshToken) { }

    /** Crea una nueva familia de refresh para un login exitoso y devuelve el token en claro. */
    @Transactional
    public String emitir(String username) {
        Usuario usuario = usuarios.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
        return emitirPara(usuario, UUID.randomUUID().toString());
    }

    /**
     * Rota un refresh vigente: lo revoca, emite otro de la misma familia y detecta reuso.
     * La revocación de la familia debe persistir aunque se rechace el token reutilizado.
     */
    @Transactional(noRollbackFor = RefreshTokenInvalidoException.class)
    public Rotacion rotar(String tokenPresentado) {
        if (tokenPresentado == null || tokenPresentado.isBlank()) {
            throw new RefreshTokenInvalidoException("Refresh token ausente");
        }
        RefreshToken actual = repositorio.findByTokenHash(hashToken(tokenPresentado))
                .orElseThrow(() -> new RefreshTokenInvalidoException("Refresh token inexistente"));
        if (actual.isRevocado()) {
            revocarFamilia(actual.getFamilia());
            throw new RefreshTokenInvalidoException("Refresh token revocado o reutilizado");
        }
        if (!actual.getExpira().isAfter(LocalDateTime.now())) {
            throw new RefreshTokenInvalidoException("Refresh token expirado");
        }
        actual.revocar();
        repositorio.save(actual);
        String nuevo = emitirPara(actual.getUsuario(), actual.getFamilia());
        return new Rotacion(actual.getUsuario().getUsername(), nuevo);
    }

    /** Revoca todos los refresh activos del usuario (logout). */
    @Transactional
    public void revocarTodosDelUsuario(String username) {
        List<RefreshToken> activos = repositorio.findByUsuarioUsernameAndRevocadoFalse(username);
        activos.forEach(RefreshToken::revocar);
        repositorio.saveAll(activos);
    }

    private String emitirPara(Usuario usuario, String familia) {
        String token = generarTokenOpaco();
        LocalDateTime ahora = LocalDateTime.now();
        RefreshToken registro = new RefreshToken(hashToken(token), usuario, UUID.randomUUID().toString(),
                familia, ahora.plus(Duration.ofMillis(duracionMs)));
        repositorio.save(registro);
        return token;
    }

    private void revocarFamilia(String familia) {
        List<RefreshToken> tokensFamilia = repositorio.findByFamilia(familia);
        tokensFamilia.forEach(RefreshToken::revocar);
        repositorio.saveAll(tokensFamilia);
    }

    private static String generarTokenOpaco() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return BASE64.encodeToString(bytes);
    }

    static String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }
}
