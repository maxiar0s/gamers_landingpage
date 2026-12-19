package cl.gamers.eventos;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.util.Locale;

/** Creación de eventos para usuarios autenticados, con slug único y fotografía opcional validada. */
@Controller
public class EventoNuevoController {

    private static final int MAX_SLUG = 80;

    private final EventoRepositorio eventos;
    private final UsuarioRepositorio usuarios;
    private final AlmacenFotos fotos;

    public EventoNuevoController(EventoRepositorio eventos, UsuarioRepositorio usuarios, AlmacenFotos fotos) {
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.fotos = fotos;
    }

    @GetMapping("/eventos/nuevo")
    public String formulario(Model model) {
        model.addAttribute("evento", new EventoForm());
        model.addAttribute("edicion", false);
        return "nuevo-evento";
    }

    @PostMapping("/eventos/nuevo")
    public String crear(@Valid @ModelAttribute("evento") EventoForm form, BindingResult errores,
                        Authentication autenticacion) {
        if (errores.hasErrors()) {
            return "nuevo-evento";
        }
        String imagenUrl = null;
        MultipartFile foto = form.getFoto();
        if (foto != null && !foto.isEmpty()) {
            try {
                imagenUrl = fotos.guardar(foto);
            } catch (IllegalArgumentException e) {
                errores.rejectValue("foto", "invalida", e.getMessage());
                return "nuevo-evento";
            }
        }
        Usuario creador = usuarios.findByUsername(autenticacion.getName()).orElseThrow();
        String slug = slugUnico(form.getNombre());
        Evento evento = new Evento(slug, form.getNombre(), form.getCategoria(), form.getJuego(), form.getPais(),
                form.getLugar(), form.getFechaInicio(), form.getExperiencia(), form.getResumen(), form.getDescripcion());
        evento.conDetalle(form.getDireccion(), form.getOrganizadores(), form.getExpositores(),
                form.isEstacionamiento(), form.isLocomocion(), form.isComidas(), form.isAlojamiento(),
                imagenUrl, EventoForm.textoOpcional(form.getVideoUrl()));
        evento.setCreador(creador);
        evento.setPublicado(true);
        eventos.save(evento);
        return "redirect:/eventos/" + slug;
    }

    private String slugUnico(String nombre) {
        String base = slugify(nombre);
        String candidato = recortar(base, MAX_SLUG);
        int sufijo = 2;
        while (eventos.findBySlug(candidato).isPresent()) {
            String terminacion = "-" + sufijo++;
            candidato = recortar(base, MAX_SLUG - terminacion.length()) + terminacion;
        }
        return candidato;
    }

    static String slugify(String nombre) {
        String texto = Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        StringBuilder slug = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                slug.append(c);
            } else if (slug.length() > 0 && slug.charAt(slug.length() - 1) != '-') {
                slug.append('-');
            }
        }
        while (slug.length() > 0 && slug.charAt(slug.length() - 1) == '-') {
            slug.deleteCharAt(slug.length() - 1);
        }
        return slug.length() == 0 ? "evento" : slug.toString();
    }

    private static String recortar(String texto, int maximo) {
        if (texto.length() <= maximo) {
            return texto;
        }
        String corte = texto.substring(0, Math.max(maximo, 1));
        int fin = corte.length();
        while (fin > 0 && corte.charAt(fin - 1) == '-') {
            fin--;
        }
        return corte.substring(0, fin);
    }

}
