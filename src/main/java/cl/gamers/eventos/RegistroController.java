package cl.gamers.eventos;

import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/** Registro público de usuarios gamer. */
@Controller
public class RegistroController {

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    public RegistroController(UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @GetMapping("/registro")
    public String formulario(Model model) {
        model.addAttribute("registro", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroForm form, BindingResult errores,
                            RedirectAttributes flash) {
        if (!form.getPassword().equals(form.getConfirmarPassword())) {
            errores.rejectValue("confirmarPassword", "distinta", "Las contraseñas no coinciden");
        }
        if (usuarios.existsByUsername(form.getUsername())) {
            errores.rejectValue("username", "duplicado", "Ese nombre de usuario ya está registrado");
        }
        if (usuarios.existsByEmail(form.getEmail())) {
            errores.rejectValue("email", "duplicado", "Ese correo ya está registrado");
        }
        if (errores.hasErrors()) {
            return "registro";
        }
        usuarios.save(new Usuario(form.getUsername(), form.getEmail(), encoder.encode(form.getPassword()),
                form.getNombreCompleto(), Set.of(Rol.GAMER)));
        flash.addFlashAttribute("registrado", form.getUsername());
        return "redirect:/login";
    }
}
