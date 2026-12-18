package cl.gamers.eventos;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Perfil del usuario autenticado: avatar, juegos de interés y notificaciones. */
@Controller
public class PerfilController {

    private final UsuarioRepositorio usuarios;

    public PerfilController(UsuarioRepositorio usuarios) { this.usuarios = usuarios; }

    @GetMapping("/perfil")
    public String perfil(Authentication autenticacion, Model model) {
        Usuario usuario = usuarios.findByUsername(autenticacion.getName()).orElseThrow();
        PerfilForm form = new PerfilForm();
        form.setNombreCompleto(usuario.getNombreCompleto());
        form.setAvatarUrl(usuario.getAvatarUrl());
        form.setJuegos(usuario.getJuegosInteres().stream().sorted().collect(java.util.stream.Collectors.joining(", ")));
        form.setNotificacionesEmail(usuario.isNotificacionesEmail());
        form.setNotificacionesPush(usuario.isNotificacionesPush());
        model.addAttribute("usuario", usuario);
        model.addAttribute("perfil", form);
        return "perfil";
    }

    @PostMapping("/perfil")
    public String guardar(@Valid @ModelAttribute("perfil") PerfilForm form, BindingResult errores,
                          Authentication autenticacion, Model model, RedirectAttributes flash) {
        Usuario usuario = usuarios.findByUsername(autenticacion.getName()).orElseThrow();
        if (errores.hasErrors()) {
            model.addAttribute("usuario", usuario);
            return "perfil";
        }
        usuario.actualizarPerfil(form.getNombreCompleto(), form.getAvatarUrl(),
                PerfilForm.separarJuegos(form.getJuegos()),
                form.isNotificacionesEmail(), form.isNotificacionesPush());
        usuarios.save(usuario);
        flash.addFlashAttribute("perfilActualizado", true);
        return "redirect:/perfil";
    }
}
