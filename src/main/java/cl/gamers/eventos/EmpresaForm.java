package cl.gamers.eventos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos del formulario de registro de una empresa. */
public class EmpresaForm {

    @NotBlank(message = "El nombre de la empresa es obligatorio")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    private String nombre;

    @Size(max = 500, message = "La descripción admite hasta 500 caracteres")
    private String descripcion;

    @Size(max = 300, message = "El sitio web admite hasta 300 caracteres")
    @Pattern(regexp = "^(?:https?://\\S+)?$", message = "El sitio web debe usar http:// o https://")
    private String sitioWeb;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getSitioWeb() { return sitioWeb; }
    public void setSitioWeb(String sitioWeb) { this.sitioWeb = sitioWeb; }
}
