package cl.gamers.eventos;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Autentica requests con header `Authorization: Bearer <JWT>` válido.
 * Un token inválido simplemente no autentica: la autorización decide luego (401 en APIs privadas).
 * Se registra explícitamente solo en la cadena de seguridad de la API (ver SeguridadConfig).
 */
public class JwtFiltroAutenticacion extends OncePerRequestFilter {
    private final JwtServicio jwt;
    private final UserDetailsService usuarios;

    public JwtFiltroAutenticacion(JwtServicio jwt, UserDetailsService usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                String token = header.substring("Bearer ".length());
                String username = jwt.extraerUsername(token);
                UserDetails user = usuarios.loadUserByUsername(username);
                var autenticacion = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (RuntimeException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
