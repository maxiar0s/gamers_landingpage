package cl.gamers.eventos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/** Datos del formulario de creación de eventos para usuarios registrados. */
public class EventoForm {

    @NotBlank(message = "El nombre del evento es obligatorio")
    @Size(min = 3, max = 160, message = "El nombre debe tener entre 3 y 160 caracteres")
    private String nombre;

    @NotBlank(message = "La categoría es obligatoria")
    @Size(max = 80, message = "La categoría admite hasta 80 caracteres")
    private String categoria;

    @NotBlank(message = "El juego es obligatorio")
    @Size(max = 100, message = "El juego admite hasta 100 caracteres")
    private String juego;

    @NotBlank(message = "El país es obligatorio")
    @Size(max = 80, message = "El país admite hasta 80 caracteres")
    private String pais;

    @NotBlank(message = "El lugar es obligatorio")
    @Size(max = 180, message = "El lugar admite hasta 180 caracteres")
    private String lugar;

    @NotBlank(message = "La dirección es obligatoria")
    @Size(max = 180, message = "La dirección admite hasta 180 caracteres")
    private String direccion;

    @NotNull(message = "La fecha y hora de inicio es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaInicio;

    @NotBlank(message = "La experiencia sugerida es obligatoria")
    @Size(max = 50, message = "La experiencia admite hasta 50 caracteres")
    private String experiencia;

    @NotBlank(message = "El resumen es obligatorio")
    @Size(max = 300, message = "El resumen admite hasta 300 caracteres")
    private String resumen;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    @Size(max = 200, message = "Los organizadores admiten hasta 200 caracteres")
    private String organizadores;

    @Size(max = 200, message = "Los expositores admiten hasta 200 caracteres")
    private String expositores;

    private boolean estacionamiento;
    private boolean locomocion;
    private boolean comidas;
    private boolean alojamiento;

    @Size(max = 300, message = "La URL del video admite hasta 300 caracteres")
    @Pattern(regexp = "^(?:https?://\\S+)?$", message = "La URL del video debe usar http:// o https://")
    private String videoUrl;

    private MultipartFile foto;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getJuego() { return juego; }
    public void setJuego(String juego) { this.juego = juego; }
    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }
    public String getLugar() { return lugar; }
    public void setLugar(String lugar) { this.lugar = lugar; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }
    public String getExperiencia() { return experiencia; }
    public void setExperiencia(String experiencia) { this.experiencia = experiencia; }
    public String getResumen() { return resumen; }
    public void setResumen(String resumen) { this.resumen = resumen; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getOrganizadores() { return organizadores; }
    public void setOrganizadores(String organizadores) { this.organizadores = organizadores; }
    public String getExpositores() { return expositores; }
    public void setExpositores(String expositores) { this.expositores = expositores; }
    public boolean isEstacionamiento() { return estacionamiento; }
    public void setEstacionamiento(boolean estacionamiento) { this.estacionamiento = estacionamiento; }
    public boolean isLocomocion() { return locomocion; }
    public void setLocomocion(boolean locomocion) { this.locomocion = locomocion; }
    public boolean isComidas() { return comidas; }
    public void setComidas(boolean comidas) { this.comidas = comidas; }
    public boolean isAlojamiento() { return alojamiento; }
    public void setAlojamiento(boolean alojamiento) { this.alojamiento = alojamiento; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public MultipartFile getFoto() { return foto; }
    public void setFoto(MultipartFile foto) { this.foto = foto; }

    /** Recorta textos opcionales y convierte vacíos en null para persistirlos igual al crear y editar. */
    public static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
