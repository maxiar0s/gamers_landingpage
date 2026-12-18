package cl.gamers.eventos;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/** Usuario registrado de GG Comunidad, con sus roles y preferencias de perfil. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    /** Contraseña codificada con BCrypt; nunca se guarda en texto plano. */
    @Column(nullable = false, length = 100)
    private String password;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(name = "avatar_url", length = 300)
    private String avatarUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_roles", joinColumns = @JoinColumn(name = "usuario_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private Set<Rol> roles = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_juegos", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "juego", nullable = false, length = 80)
    private Set<String> juegosInteres = new HashSet<>();

    @Column(name = "notificaciones_email", nullable = false)
    private boolean notificacionesEmail = true;

    @Column(name = "notificaciones_push", nullable = false)
    private boolean notificacionesPush;

    @Column(nullable = false)
    private boolean enabled = true;

    protected Usuario() { }

    public Usuario(String username, String email, String password, String nombreCompleto, Set<Rol> roles) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.nombreCompleto = nombreCompleto;
        this.roles.addAll(roles);
    }

    /** Actualiza los datos que el usuario puede editar desde su perfil. */
    public void actualizarPerfil(String nombreCompleto, String avatarUrl, Set<String> juegosInteres,
                                 boolean notificacionesEmail, boolean notificacionesPush) {
        this.nombreCompleto = nombreCompleto;
        this.avatarUrl = avatarUrl;
        this.juegosInteres = new HashSet<>(juegosInteres);
        this.notificacionesEmail = notificacionesEmail;
        this.notificacionesPush = notificacionesPush;
    }

    public void addRol(Rol rol) { this.roles.add(rol); }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getAvatarUrl() { return avatarUrl; }
    public Set<Rol> getRoles() { return roles; }
    public Set<String> getJuegosInteres() { return juegosInteres; }
    public boolean isNotificacionesEmail() { return notificacionesEmail; }
    public boolean isNotificacionesPush() { return notificacionesPush; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
