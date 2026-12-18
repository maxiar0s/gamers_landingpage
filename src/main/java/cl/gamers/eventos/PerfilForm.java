package cl.gamers.eventos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Datos editables del perfil: avatar, juegos de interés y notificaciones. */
public class PerfilForm {

    public static final int MAX_JUEGOS = 20;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    private String nombreCompleto;

    @Size(max = 300, message = "La URL del avatar admite hasta 300 caracteres")
    private String avatarUrl;

    @Size(max = 600, message = "La lista de juegos admite hasta 600 caracteres")
    private String juegos;

    private boolean notificacionesEmail;
    private boolean notificacionesPush;

    /** Convierte "Valorant, Retro, " en un conjunto sin vacíos, sin repetidos y acotado. */
    public static Set<String> separarJuegos(String texto) {
        if (texto == null) return Set.of();
        return Arrays.stream(texto.split(","))
                .map(String::trim)
                .filter(juego -> !juego.isEmpty())
                .map(juego -> juego.length() > 80 ? juego.substring(0, 80) : juego)
                .limit(MAX_JUEGOS)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getJuegos() { return juegos; }
    public void setJuegos(String juegos) { this.juegos = juegos; }
    public boolean isNotificacionesEmail() { return notificacionesEmail; }
    public void setNotificacionesEmail(boolean notificacionesEmail) { this.notificacionesEmail = notificacionesEmail; }
    public boolean isNotificacionesPush() { return notificacionesPush; }
    public void setNotificacionesPush(boolean notificacionesPush) { this.notificacionesPush = notificacionesPush; }
}
