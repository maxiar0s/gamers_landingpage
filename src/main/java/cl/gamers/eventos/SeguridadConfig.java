package cl.gamers.eventos;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
public class SeguridadConfig {

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /** El filtro JWT solo debe correr dentro de la cadena de la API, no como filtro global del contenedor. */
    @Bean JwtFiltroAutenticacion jwtFiltro(JwtServicio jwt, UserDetailsService users) {
        return new JwtFiltroAutenticacion(jwt, users);
    }

    @Bean FilterRegistrationBean<JwtFiltroAutenticacion> jwtFiltroRegistro(JwtFiltroAutenticacion filtro) {
        FilterRegistrationBean<JwtFiltroAutenticacion> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }

    @Bean AuthenticationEntryPoint apiEntryPoint() {
        return (request, response, ex) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"No autorizado\"}");
        };
    }

    /** API REST: sin sesión ni CSRF (autenticación por header Bearer). Públicas: login, refresh y listado de eventos. */
    @Bean @Order(1) SecurityFilterChain api(HttpSecurity http, JwtFiltroAutenticacion filtro,
                                            AuthenticationEntryPoint entryPoint) throws Exception {
        return http.securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                    .requestMatchers(HttpMethod.POST, "/api/login", "/api/refresh").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/eventos").permitAll()
                    .requestMatchers("/api/**").authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint))
                .headers(headers -> {
                    headers.referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER));
                    headers.permissionsPolicy(perm -> perm.policy("geolocation=(), microphone=(), camera=()"));
                    headers.httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000));
                })
                .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** Web Thymeleaf: login por formulario con sesión y CSRF, como en las semanas anteriores. */
    @Bean @Order(2) SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/eventos", "/registro", "/css/**", "/media/**", "/error").permitAll()
                    .requestMatchers("/empresa/registro").authenticated()
                    .requestMatchers("/empresa", "/empresa/**").hasRole("EMPRESA")
                    .requestMatchers("/eventos/**").authenticated()
                    .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll())
                .headers(headers -> {
                        headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; style-src 'self' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com; img-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'"));
                        headers.referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN));
                        headers.permissionsPolicy(perm -> perm.policy("geolocation=(), microphone=(), camera=()"));
                        headers.httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000));
                        headers.frameOptions(Customizer.withDefaults());
                })
                .build();
    }
}
