package cl.gamers.eventos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Guarda las fotografías de eventos con nombre UUID bajo el directorio configurable `app.media.dir`. */
@Component
public class AlmacenFotos {

    static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp");

    private final Path directorio;

    public AlmacenFotos(@Value("${app.media.dir:./uploads}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    /** Valida y guarda la foto; devuelve la URL pública `/media/<uuid>.<ext>`. */
    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("La fotografía está vacía");
        }
        validarNombreOriginal(archivo.getOriginalFilename());
        String extension = extensionPermitida(archivo.getContentType());
        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("La fotografía no puede superar los 5 MB");
        }
        String nombre = UUID.randomUUID() + extension;
        Path destino = directorio.resolve(nombre).normalize();
        if (!destino.startsWith(directorio)) {
            throw new IllegalArgumentException("Ruta de archivo no permitida");
        }
        try {
            Files.createDirectories(directorio);
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la fotografía", e);
        }
        return "/media/" + nombre;
    }

    private static void validarNombreOriginal(String original) {
        if (original != null && (original.contains("..") || original.contains("/") || original.contains("\\"))) {
            throw new IllegalArgumentException("Nombre de archivo no permitido");
        }
    }

    private static String extensionPermitida(String contentType) {
        String tipo = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT).trim();
        String extension = EXTENSIONES.get(tipo);
        if (extension == null) {
            throw new IllegalArgumentException("Formato no permitido: usa PNG, JPG o WebP");
        }
        return extension;
    }
}
