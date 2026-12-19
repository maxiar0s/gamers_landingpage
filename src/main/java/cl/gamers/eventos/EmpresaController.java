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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Registro de empresas y gestión de sus marcas, secciones de publicación y eventos. */
@Controller
public class EmpresaController {

    private final EmpresaRepositorio empresas;
    private final UsuarioRepositorio usuarios;
    private final MarcaRepositorio marcas;
    private final EventoRepositorio eventos;

    public EmpresaController(EmpresaRepositorio empresas, UsuarioRepositorio usuarios,
                             MarcaRepositorio marcas, EventoRepositorio eventos) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.marcas = marcas;
        this.eventos = eventos;
    }

    @GetMapping("/empresa/registro")
    public String registroForm(Model model) {
        model.addAttribute("empresa", new EmpresaForm());
        return "empresa-registro";
    }

    @PostMapping("/empresa/registro")
    @Transactional
    public String registrar(@Valid @ModelAttribute("empresa") EmpresaForm form, BindingResult errores,
                            Authentication autenticacion, RedirectAttributes flash) {
        String username = autenticacion.getName();
        if (empresas.findByUsuarioUsername(username).isPresent()) {
            return "redirect:/empresa";
        }
        if (errores.hasErrors()) {
            return "empresa-registro";
        }
        Usuario usuario = usuarios.findByUsername(username).orElseThrow();
        empresas.save(new Empresa(form.getNombre().trim(), EventoForm.textoOpcional(form.getDescripcion()),
                EventoForm.textoOpcional(form.getSitioWeb()), usuario));
        usuario.addRol(Rol.EMPRESA);
        usuarios.save(usuario);
        flash.addFlashAttribute("empresaRegistrada", true);
        return "redirect:/empresa";
    }

    @GetMapping("/empresa")
    @Transactional(readOnly = true)
    public String panel(Authentication autenticacion, Model model) {
        String username = autenticacion.getName();
        Empresa empresa = empresas.findByUsuarioUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa no encontrada"));
        model.addAttribute("empresa", empresa);
        model.addAttribute("marcas", marcas.findByEmpresaUsuarioUsernameOrderByIdAsc(username));
        return "empresa-panel";
    }

    @GetMapping("/empresa/marcas")
    public String nuevaMarca(Model model) {
        model.addAttribute("marca", new MarcaForm());
        prepararFormulario(model, false, null);
        return "marca-form";
    }

    @PostMapping("/empresa/marcas")
    @Transactional
    public String crearMarca(@Valid @ModelAttribute("marca") MarcaForm form, BindingResult errores,
                             Authentication autenticacion, Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            prepararFormulario(model, false, null);
            return "marca-form";
        }
        Empresa empresa = cargarEmpresa(autenticacion.getName());
        Marca marca = new Marca(form.getNombre().trim(), EventoForm.textoOpcional(form.getDescripcion()),
                EventoForm.textoOpcional(form.getLogoUrl()), empresa);
        marca.conContenido(form.getSecciones(), eventosDe(form.getEventos()));
        marcas.save(marca);
        flash.addFlashAttribute("marcaGuardada", "Marca creada correctamente.");
        return "redirect:/empresa";
    }

    @GetMapping("/empresa/marcas/{id}/editar")
    @Transactional(readOnly = true)
    public String editarMarca(@PathVariable Long id, Authentication autenticacion, Model model) {
        Marca marca = cargarMarcaPropia(id, autenticacion);
        MarcaForm form = new MarcaForm();
        form.setNombre(marca.getNombre());
        form.setDescripcion(marca.getDescripcion());
        form.setLogoUrl(marca.getLogoUrl());
        form.setSecciones(new HashSet<>(marca.getSecciones()));
        form.setEventos(marca.getEventos().stream().map(Evento::getId).collect(Collectors.toSet()));
        model.addAttribute("marca", form);
        prepararFormulario(model, true, id);
        return "marca-form";
    }

    @PostMapping("/empresa/marcas/{id}/editar")
    @Transactional
    public String actualizarMarca(@PathVariable Long id, @Valid @ModelAttribute("marca") MarcaForm form,
                                  BindingResult errores, Authentication autenticacion, Model model,
                                  RedirectAttributes flash) {
        Marca marca = cargarMarcaPropia(id, autenticacion);
        if (errores.hasErrors()) {
            prepararFormulario(model, true, id);
            return "marca-form";
        }
        marca.actualizar(form.getNombre().trim(), EventoForm.textoOpcional(form.getDescripcion()),
                EventoForm.textoOpcional(form.getLogoUrl()), form.getSecciones(), eventosDe(form.getEventos()));
        marcas.save(marca);
        flash.addFlashAttribute("marcaGuardada", "Marca actualizada correctamente.");
        return "redirect:/empresa";
    }

    private Empresa cargarEmpresa(String username) {
        return empresas.findByUsuarioUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa no encontrada"));
    }

    private Marca cargarMarcaPropia(Long id, Authentication autenticacion) {
        Marca marca = marcas.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca no encontrada"));
        Empresa empresa = marca.getEmpresa();
        if (empresa == null || empresa.getUsuario() == null
                || !autenticacion.getName().equals(empresa.getUsuario().getUsername())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes editar marcas de otra empresa");
        }
        return marca;
    }

    private Set<Evento> eventosDe(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        return new HashSet<>(eventos.findAllById(ids));
    }

    private void prepararFormulario(Model model, boolean edicion, Long marcaId) {
        model.addAttribute("secciones", SeccionSitio.values());
        model.addAttribute("eventos", eventos.findAll());
        model.addAttribute("edicion", edicion);
        if (marcaId != null) {
            model.addAttribute("marcaId", marcaId);
        }
    }
}
