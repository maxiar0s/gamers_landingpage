package cl.gamers.eventos;

/** Roles de la comunidad. Se guardan en `usuario_roles` y se traducen a authorities de Spring Security. */
public enum Rol {
    GAMER,
    ORGANIZADOR,
    EMPRESA,
    ADMIN;

    /** Nombre que espera Spring Security en las authorities (por ejemplo `ROLE_GAMER`). */
    public String authority() { return "ROLE_" + name(); }
}
