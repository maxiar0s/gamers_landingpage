package cl.gamers.eventos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Evento gamer persistido en la tabla `eventos` (misma tabla creada por database/eventos.sql). */
@Entity
@Table(name = "eventos")
public class Evento {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy, HH:mm", Locale.forLanguageTag("es-CL"));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 160)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 100)
    private String juego;

    @Column(nullable = false, length = 80)
    private String pais;

    @Column(nullable = false, length = 180)
    private String lugar;

    @Column(length = 180)
    private String direccion;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(nullable = false, length = 50)
    private String experiencia;

    @Column(nullable = false, length = 300)
    private String resumen;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(length = 200)
    private String organizadores;

    @Column(length = 200)
    private String expositores;

    @Column(nullable = false)
    private boolean estacionamiento;

    @Column(nullable = false)
    private boolean locomocion;

    @Column(nullable = false)
    private boolean comidas;

    @Column(nullable = false)
    private boolean alojamiento;

    @Column(name = "imagen_url", length = 300)
    private String imagenUrl;

    @Column(name = "video_url", length = 300)
    private String videoUrl;

    @Column(nullable = false)
    private boolean publicado = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creador_id")
    private Usuario creador;

    protected Evento() { }

    public Evento(String slug, String nombre, String categoria, String juego, String pais,
                  String lugar, LocalDateTime fechaInicio, String experiencia, String resumen, String descripcion) {
        this.slug = slug;
        this.nombre = nombre;
        this.categoria = categoria;
        this.juego = juego;
        this.pais = pais;
        this.lugar = lugar;
        this.fechaInicio = fechaInicio;
        this.experiencia = experiencia;
        this.resumen = resumen;
        this.descripcion = descripcion;
    }

    /** Completa los detalles del evento (dirección, organizadores, servicios, expositores y multimedia). */
    public Evento conDetalle(String direccion, String organizadores, String expositores,
                             boolean estacionamiento, boolean locomocion, boolean comidas, boolean alojamiento,
                             String imagenUrl, String videoUrl) {
        this.direccion = direccion;
        this.organizadores = organizadores;
        this.expositores = expositores;
        this.estacionamiento = estacionamiento;
        this.locomocion = locomocion;
        this.comidas = comidas;
        this.alojamiento = alojamiento;
        this.imagenUrl = imagenUrl;
        this.videoUrl = videoUrl;
        return this;
    }

    /** Actualiza los datos editables del evento sin cambiar su slug, creador ni estado de publicación. */
    public Evento actualizarDetalle(String nombre, String categoria, String juego, String pais,
                                    String lugar, LocalDateTime fechaInicio, String experiencia,
                                    String resumen, String descripcion, String direccion,
                                    String organizadores, String expositores,
                                    boolean estacionamiento, boolean locomocion, boolean comidas,
                                    boolean alojamiento, String imagenUrl, String videoUrl) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.juego = juego;
        this.pais = pais;
        this.lugar = lugar;
        this.fechaInicio = fechaInicio;
        this.experiencia = experiencia;
        this.resumen = resumen;
        this.descripcion = descripcion;
        return conDetalle(direccion, organizadores, expositores, estacionamiento, locomocion,
                comidas, alojamiento, imagenUrl, videoUrl);
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public String getJuego() { return juego; }
    public String getPais() { return pais; }
    public String getLugar() { return lugar; }
    public String getDireccion() { return direccion; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public String getExperiencia() { return experiencia; }
    public String getResumen() { return resumen; }
    public String getDescripcion() { return descripcion; }
    public String getOrganizadores() { return organizadores; }
    public String getExpositores() { return expositores; }
    public boolean isEstacionamiento() { return estacionamiento; }
    public boolean isLocomocion() { return locomocion; }
    public boolean isComidas() { return comidas; }
    public boolean isAlojamiento() { return alojamiento; }
    public String getImagenUrl() { return imagenUrl; }
    public String getVideoUrl() { return videoUrl; }
    public boolean isPublicado() { return publicado; }

    @JsonIgnore
    public Usuario getCreador() { return creador; }

    public void setCreador(Usuario creador) { this.creador = creador; }
    public void setPublicado(boolean publicado) { this.publicado = publicado; }

    /** Fecha legible para las plantillas y la API, sin depender de extensiones de Thymeleaf. */
    public String getFechaTexto() { return fechaInicio.format(FORMATO_FECHA); }

    /** Servicios disponibles, en orden fijo, para mostrarlos en la ficha. */
    public List<String> getServicios() {
        List<String> servicios = new ArrayList<>();
        if (estacionamiento) servicios.add("Estacionamiento");
        if (locomocion) servicios.add("Locomoción colectiva");
        if (comidas) servicios.add("Servicio de comidas");
        if (alojamiento) servicios.add("Alojamiento");
        return servicios;
    }
}
