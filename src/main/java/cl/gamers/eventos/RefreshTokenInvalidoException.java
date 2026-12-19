package cl.gamers.eventos;

/** Refresh token inexistente, expirado, revocado o reutilizado. El controlador lo traduce a 401. */
public class RefreshTokenInvalidoException extends RuntimeException {
    public RefreshTokenInvalidoException(String mensaje) {
        super(mensaje);
    }
}
