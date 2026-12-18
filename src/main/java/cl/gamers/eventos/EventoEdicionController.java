package cl.gamers.eventos;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Edición de eventos reservada al creador del evento o a un administrador. */
@Controller
public class EventoEdicionController {

    private final EventoRepositorio eventos;
    private final AlmacenFotos fotos;

    public EventoEdicionController(EventoRepositorio eventos, AlmacenFotos fotos) {
        this.eventos = eventos;
        this.fotos = fotos;
    }

    @GetMapping("/eventos/{slug}/editar")
    @Transactional(readOnly = true)
    public String formulario(@PathVariable String slug, Authentication autenticacion, Model model) {
        Evento evento = cargarAutorizado(slug, autenticacion);
        model.addAttribute("evento", aFormulario(evento));
        prepararModoEdicion(model, slug);
        return "nuevo-evento";
    }

    @PostMapping("/eventos/{slug}/editar")
    @Transactional
    public String actualizar(@PathVariable String slug, @Valid @ModelAttribute("evento") EventoForm form,
                             BindingResult errores, Authentication autenticacion, Model model,
                             RedirectAttributes flash) {
        Evento evento = cargarAutorizado(slug, autenticacion);
        if (errores.hasErrors()) {
            prepararModoEdicion(model, slug);
            return "nuevo-evento";
        }
        String imagenUrl = evento.getImagenUrl();
        MultipartFile foto = form.getFoto();
        if (foto != null && !foto.isEmpty()) {
            try {
                imagenUrl = fotos.guardar(foto);
            } catch (IllegalArgumentException e) {
                errores.rejectValue("foto", "invalida", e.getMessage());
                prepararModoEdicion(model, slug);
                return "nuevo-evento";
            }
        }
        evento.actualizarDetalle(form.getNombre(), form.getCategoria(), form.getJuego(), form.getPais(),
                form.getLugar(), form.getFechaInicio(), form.getExperiencia(), form.getResumen(),
                form.getDescripcion(), form.getDireccion(), form.getOrganizadores(), form.getExpositores(),
                form.isEstacionamiento(), form.isLocomocion(), form.isComidas(), form.isAlojamiento(),
                imagenUrl, EventoForm.textoOpcional(form.getVideoUrl()));
        eventos.save(evento);
        flash.addFlashAttribute("mensaje", "Evento actualizado correctamente.");
        return "redirect:/eventos/" + evento.getSlug();
    }

    private Evento cargarAutorizado(String slug, Authentication autenticacion) {
        Evento evento = eventos.findBySlugConCreador(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!EventoController.puedeEditar(evento, autenticacion)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return evento;
    }

    private static void prepararModoEdicion(Model model, String slug) {
        model.addAttribute("slug", slug);
        model.addAttribute("edicion", true);
    }

    private static EventoForm aFormulario(Evento evento) {
        EventoForm form = new EventoForm();
        form.setNombre(evento.getNombre());
        form.setCategoria(evento.getCategoria());
        form.setJuego(evento.getJuego());
        form.setPais(evento.getPais());
        form.setLugar(evento.getLugar());
        form.setDireccion(evento.getDireccion());
        form.setFechaInicio(evento.getFechaInicio());
        form.setExperiencia(evento.getExperiencia());
        form.setResumen(evento.getResumen());
        form.setDescripcion(evento.getDescripcion());
        form.setOrganizadores(evento.getOrganizadores());
        form.setExpositores(evento.getExpositores());
        form.setEstacionamiento(evento.isEstacionamiento());
        form.setLocomocion(evento.isLocomocion());
        form.setComidas(evento.isComidas());
        form.setAlojamiento(evento.isAlojamiento());
        form.setVideoUrl(evento.getVideoUrl());
        return form;
    }
}
