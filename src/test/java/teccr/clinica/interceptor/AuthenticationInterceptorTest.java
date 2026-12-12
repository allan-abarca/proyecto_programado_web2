package teccr.clinica.interceptor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Usuario;
import teccr.clinica.service.UsuarioService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de seguridad y perfiles: comprueban qué puede hacer cada tipo de usuario.
 * Simulan que el usuario ya inició sesión guardándolo en la sesión con el nombre "usuario".
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthenticationInterceptorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario paciente;
    private Usuario admin;

    @BeforeEach
    void setUp() {
        paciente = usuarioService.registrar(
                "segPaciente", "clave123", "Paciente Seguridad", "seg-paciente@prueba.com", Usuario.Tipo.PACIENTE);
        admin = usuarioService.registrar(
                "segAdmin", "clave123", "Admin Seguridad", "seg-admin@prueba.com", Usuario.Tipo.ADMIN);
    }

    @Test
    void sinSesionLasRutasProtegidasRedirigenAlLogin() throws Exception {
        mockMvc.perform(get("/paciente/citas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=no_autenticado"));

        mockMvc.perform(get("/admin/agenda"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=no_autenticado"));
    }

    @Test
    void pacienteNoPuedeEntrarALaZonaDeAdministracion() throws Exception {
        mockMvc.perform(get("/admin/agenda").sessionAttr("usuario", paciente))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?error=sin_permiso"));
    }

    @Test
    void adminNoPuedeEntrarALaZonaDePacientes() throws Exception {
        mockMvc.perform(get("/paciente/citas").sessionAttr("usuario", admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?error=sin_permiso"));
    }

    @Test
    void cadaPerfilAccedeASuPropiaZona() throws Exception {
        mockMvc.perform(get("/paciente/citas").sessionAttr("usuario", paciente))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/agenda").sessionAttr("usuario", admin))
                .andExpect(status().isOk());
    }

    @Test
    void lasPaginasPublicasNoPidenSesion() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/registro")).andExpect(status().isOk());
    }

    @Test
    void usuarioConSesionNoVuelveAVerElLogin() throws Exception {
        mockMvc.perform(get("/login").sessionAttr("usuario", paciente))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/paciente/inicio"));

        mockMvc.perform(get("/login").sessionAttr("usuario", admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/inicio"));
    }
}
