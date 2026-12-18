package cl.gamers.eventos;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RegistroControllerTests {

    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private MockMvc mvc;

    @BeforeEach void preparar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new RegistroController(usuarios, encoder))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .setValidator(validador).build();
        when(usuarios.existsByUsername(anyString())).thenReturn(false);
        when(usuarios.existsByEmail(anyString())).thenReturn(false);
        when(encoder.encode(anyString())).thenReturn("$2a$10$hashDePrueba");
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder registroValido() {
        return post("/registro")
                .param("username", "nuevo-jugador")
                .param("email", "nuevo@gg.cl")
                .param("nombreCompleto", "Nuevo Jugador")
                .param("password", "clave-segura-123")
                .param("confirmarPassword", "clave-segura-123");
    }

    @Test void elFormularioSeMuestraVacio() throws Exception {
        mvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeExists("registro"));
    }

    @Test void unRegistroValidoGuardaLaClaveCodificadaYRedirigeAlLogin() throws Exception {
        mvc.perform(registroValido())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("registrado", "nuevo-jugador"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertEquals("nuevo-jugador", guardado.getUsername());
        assertEquals("nuevo@gg.cl", guardado.getEmail());
        assertEquals(Set.of(Rol.GAMER), guardado.getRoles());
        assertEquals("$2a$10$hashDePrueba", guardado.getPassword());
        assertNotEquals("clave-segura-123", guardado.getPassword(), "La clave nunca se guarda en texto plano");
    }

    @Test void contrasenasDistintasVuelvenAlFormularioSinGuardar() throws Exception {
        mvc.perform(post("/registro")
                        .param("username", "nuevo-jugador").param("email", "nuevo@gg.cl")
                        .param("nombreCompleto", "Nuevo Jugador")
                        .param("password", "clave-segura-123").param("confirmarPassword", "otra-clave-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registro", "confirmarPassword"));
        verify(usuarios, never()).save(any());
    }

    @Test void usuarioYCorreoDuplicadosSeInformanEnSuCampo() throws Exception {
        when(usuarios.existsByUsername("nuevo-jugador")).thenReturn(true);
        when(usuarios.existsByEmail("nuevo@gg.cl")).thenReturn(true);
        mvc.perform(registroValido())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registro", "username"))
                .andExpect(model().attributeHasFieldErrors("registro", "email"));
        verify(usuarios, never()).save(any());
    }

    @Test void datosInvalidosSeRechazanSinGuardar() throws Exception {
        mvc.perform(post("/registro")
                        .param("username", "ab").param("email", "no-es-correo")
                        .param("nombreCompleto", "").param("password", "corta")
                        .param("confirmarPassword", "corta"))
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registro", "username", "email", "nombreCompleto", "password"));
        verify(usuarios, never()).save(any());
    }
}
