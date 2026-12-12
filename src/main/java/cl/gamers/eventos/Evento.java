package cl.gamers.eventos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Evento gamer persistido en la tabla `eventos` (misma tabla creada por database/eventos.sql). */
@Entity
@Table(name = "eventos")
public class Evento {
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

    @Column(nullable = false, length = 80)
    private String fecha;

    @Column(nullable = false, length = 50)
    private String experiencia;

    @Column(nullable = false, length = 300)
    private String resumen;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    protected Evento() { }

    public Evento(String slug, String nombre, String categoria, String juego, String pais,
                  String lugar, String fecha, String experiencia, String resumen, String descripcion) {
        this.slug = slug;
        this.nombre = nombre;
        this.categoria = categoria;
        this.juego = juego;
        this.pais = pais;
        this.lugar = lugar;
        this.fecha = fecha;
        this.experiencia = experiencia;
        this.resumen = resumen;
        this.descripcion = descripcion;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public String getJuego() { return juego; }
    public String getPais() { return pais; }
    public String getLugar() { return lugar; }
    public String getFecha() { return fecha; }
    public String getExperiencia() { return experiencia; }
    public String getResumen() { return resumen; }
    public String getDescripcion() { return descripcion; }
}
