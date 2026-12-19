package cl.gamers.eventos;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Controller
public class EventoController {
    private final EventoCatalogo catalogo;
    private final MarcaRepositorio marcas;

    public EventoController(EventoCatalogo catalogo, MarcaRepositorio marcas) {
        this.catalogo = catalogo;
        this.marcas = marcas;
    }

    @GetMapping({"/", "/eventos"})
    public String eventos(@RequestParam(required = false, defaultValue = "") String q,
                          @RequestParam(required = false, defaultValue = "") String categoria,
                          @RequestParam(required = false, defaultValue = "") String juego,
                          @RequestParam(required = false, defaultValue = "") String pais,
                          @RequestParam(required = false, defaultValue = "") String experiencia,
                          @RequestParam(required = false, defaultValue = "") String desde,
                          @RequestParam(required = false, defaultValue = "") String hasta, Model model) {
        model.addAttribute("eventos", catalogo.buscar(q, categoria, juego, pais, experiencia, desde, hasta));
        model.addAttribute("recientes", catalogo.recientes());
        model.addAttribute("proximos", catalogo.proximos(LocalDateTime.now()));
        model.addAttribute("populares", catalogo.popularesMuestra());
        model.addAttribute("marcasInicio", marcas.buscarPorSeccion(SeccionSitio.INICIO));
        model.addAttribute("q", q); model.addAttribute("categoria", categoria); model.addAttribute("juego", juego);
        model.addAttribute("pais", pais); model.addAttribute("experiencia", experiencia);
        model.addAttribute("desde", desde); model.addAttribute("hasta", hasta);
        return "eventos";
    }

    @GetMapping("/eventos/{slug}")
    public String detalle(@PathVariable String slug, Model model) {
        Evento evento = catalogo.porSlugConCreador(slug)
                .or(() -> catalogo.porSlug(slug))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("evento", evento);
        model.addAttribute("marcasEvento", marcas.buscarPorEventoYSeccion(evento.getId(), SeccionSitio.EVENTO));
        model.addAttribute("puedeEditar", puedeEditar(evento, SecurityContextHolder.getContext().getAuthentication()));
        return "detalle";
    }

    static boolean puedeEditar(Evento evento, Authentication autenticacion) {
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken) {
            return false;
        }
        if (autenticacion.getAuthorities().stream()
                .anyMatch(authority -> Rol.ADMIN.authority().equals(authority.getAuthority()))) {
            return true;
        }
        Usuario creador = evento.getCreador();
        return creador != null && creador.getUsername() != null
                && creador.getUsername().equals(autenticacion.getName());
    }

    @GetMapping("/login") public String login() { return "login"; }
}
