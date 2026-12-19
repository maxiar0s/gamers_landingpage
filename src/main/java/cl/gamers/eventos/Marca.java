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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/** Marca de una empresa, con las secciones del sitio donde se publica y los eventos en que participa. */
@Entity
@Table(name = "marcas")
public class Marca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(name = "logo_url", length = 300)
    private String logoUrl;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "marca_secciones", joinColumns = @JoinColumn(name = "marca_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "seccion", nullable = false, length = 20)
    private Set<SeccionSitio> secciones = new HashSet<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "marca_eventos",
            joinColumns = @JoinColumn(name = "marca_id"),
            inverseJoinColumns = @JoinColumn(name = "evento_id"))
    private Set<Evento> eventos = new HashSet<>();

    protected Marca() { }

    public Marca(String nombre, String descripcion, String logoUrl, Empresa empresa) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.logoUrl = logoUrl;
        this.empresa = empresa;
    }

    /** Asigna las secciones y eventos de la marca usando copias para no compartir colecciones mutables. */
    public Marca conContenido(Set<SeccionSitio> secciones, Set<Evento> eventos) {
        this.secciones = secciones == null ? new HashSet<>() : new HashSet<>(secciones);
        this.eventos = eventos == null ? new HashSet<>() : new HashSet<>(eventos);
        return this;
    }

    /** Actualiza los datos editables de la marca sin cambiar su empresa propietaria. */
    public void actualizar(String nombre, String descripcion, String logoUrl,
                           Set<SeccionSitio> secciones, Set<Evento> eventos) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.logoUrl = logoUrl;
        conContenido(secciones, eventos);
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getLogoUrl() { return logoUrl; }
    public Empresa getEmpresa() { return empresa; }
    public Set<SeccionSitio> getSecciones() { return secciones; }
    public Set<Evento> getEventos() { return eventos; }
}
