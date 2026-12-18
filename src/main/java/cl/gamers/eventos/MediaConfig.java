package cl.gamers.eventos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** Publica las fotografías guardadas en `app.media.dir` bajo la ruta estática `/media/**`. */
@Configuration
public class MediaConfig implements WebMvcConfigurer {

    private final String directorio;

    public MediaConfig(@Value("${app.media.dir:./uploads}") String directorio) {
        this.directorio = directorio;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = Path.of(directorio).toAbsolutePath().normalize().toUri().toString();
        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }
        registry.addResourceHandler("/media/**").addResourceLocations(ubicacion);
    }
}
