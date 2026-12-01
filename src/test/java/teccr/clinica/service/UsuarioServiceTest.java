package teccr.clinica.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.UsuarioRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @BeforeEach
    void setUp() {
        usuarioRepository.deleteAll();
    }

    @Test
    void registroNormalizaNombreDeUsuarioYRechazaDuplicadosSinDistinguirMayusculas() {
        Usuario registrado = usuarioService.registrar(
                "  pacienteNuevo ", "clave123", "Paciente Nuevo", "nuevo@correo.com", Usuario.Tipo.PACIENTE);

        assertEquals("pacienteNuevo", registrado.getUsername());
        assertTrue(usuarioService.existeUsername("PACIENTENUEVO"));
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(
                "PACIENTENUEVO", "clave123", "Otro Paciente", "otro@correo.com", Usuario.Tipo.PACIENTE));
    }

    @Test
    void registroRechazaDatosObligatoriosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(
                "  ", "clave123", "Paciente", "p@correo.com", Usuario.Tipo.PACIENTE));
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(
                "pacienteNuevo", "   ", "Paciente", "p@correo.com", Usuario.Tipo.PACIENTE));
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(
                "pacienteNuevo", "clave123", " ", "p@correo.com", Usuario.Tipo.PACIENTE));
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(
                "pacienteNuevo", "clave123", "Paciente", " ", Usuario.Tipo.PACIENTE));
    }

    @Test
    void autenticacionRechazaCredencialesVaciasOIncorrectasYAlmacenaHash() {
        Usuario registrado = usuarioService.registrar(
                "pacienteNuevo", "clave123", "Paciente Nuevo", "nuevo@correo.com", Usuario.Tipo.PACIENTE);

        assertNotEquals("clave123", registrado.getPassword());
        assertTrue(usuarioService.autenticar(null, "clave").isEmpty());
        assertTrue(usuarioService.autenticar("pacienteNuevo", " ").isEmpty());
        assertTrue(usuarioService.autenticar("pacienteNuevo", "incorrecta").isEmpty());
        assertTrue(usuarioService.autenticar(" PACIENTENUEVO ", "clave123").isPresent());
    }
}
