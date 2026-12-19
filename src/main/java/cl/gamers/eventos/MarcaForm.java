package cl.gamers.eventos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.Set;

/** Datos del formulario para crear o editar una marca de la empresa autenticada. */
public class MarcaForm {

    @NotBlank(message = "El nombre de la marca es obligatorio")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    private String nombre;

    @NotBlank(message = "La descripción de la marca es obligatoria")
    @Size(max = 500, message = "La descripción admite hasta 500 caracteres")
    private String descripcion;

    @Size(max = 300, message = "El logo admite hasta 300 caracteres")
    @Pattern(regexp = "^(?:https?://\\S+|/\\S*)?$", message = "El logo debe ser una URL http(s) o una ruta /...")
    private String logoUrl;

    @NotEmpty(message = "Selecciona al menos una sección del sitio")
    private Set<SeccionSitio> secciones = new HashSet<>();

    private Set<Long> eventos = new HashSet<>();

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public Set<SeccionSitio> getSecciones() { return secciones; }
    public void setSecciones(Set<SeccionSitio> secciones) { this.secciones = secciones; }
    public Set<Long> getEventos() { return eventos; }
    public void setEventos(Set<Long> eventos) { this.eventos = eventos; }
}
