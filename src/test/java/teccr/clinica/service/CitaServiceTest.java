package teccr.clinica.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Cita;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.CitaRepository;
import teccr.clinica.repository.UsuarioRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CitaServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CitaService citaService;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario paciente;
    private Usuario otroPaciente;
    private Usuario admin;
    private LocalDate fechaFutura;

    @BeforeEach
    void setUp() {
        citaRepository.deleteAll();
        usuarioRepository.deleteAll();
        admin = usuarioService.registrar(
                "adminPrueba", "clave123", "Administración", "admin@prueba.com", Usuario.Tipo.ADMIN);
        paciente = usuarioService.registrar(
                "pacienteUno", "clave123", "Paciente Uno", "uno@prueba.com", Usuario.Tipo.PACIENTE);
        otroPaciente = usuarioService.registrar(
                "pacienteDos", "clave123", "Paciente Dos", "dos@prueba.com", Usuario.Tipo.PACIENTE);
        fechaFutura = citaService.proximoDiaHabil(LocalDate.now().plusDays(30));
    }

    @Test
    void crearCitaExigePacientePersistidoFechaFuturaDiaHabilYHorarioOfrecido() {
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(null, fechaFutura, LocalTime.of(9, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(admin, fechaFutura, LocalTime.of(9, 0)));
        Usuario pacienteInexistente = new Usuario(999L, "otro", "clave", "Otro", "otro@correo.com",
                Usuario.Tipo.PACIENTE);
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(pacienteInexistente, fechaFutura, LocalTime.of(9, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(paciente, LocalDate.now().minusDays(1), LocalTime.of(9, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(paciente, LocalDate.now(), LocalTime.MIN));
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(paciente, fechaFutura, LocalTime.of(12, 0)));

        LocalDate finDeSemana = fechaFutura.with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(paciente, finDeSemana, LocalTime.of(9, 0)));
    }

    @Test
    void noPermiteDuplicarHorarioYCancelarLoLiberaConservandoHistorial() {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        assertThrows(IllegalArgumentException.class,
                () -> citaService.crear(otroPaciente, fechaFutura, LocalTime.of(9, 0)));
        citaService.cancelar(cita.getId(), paciente);

        assertEquals(Cita.Estado.CANCELADA,
                citaRepository.findById(cita.getId()).orElseThrow().getEstado());
        assertTrue(citaService.estaDisponible(fechaFutura, LocalTime.of(9, 0)));
        assertEquals(Cita.Estado.CANCELADA, citaService.citasDePaciente(paciente).get(0).getEstado());
        assertThrows(IllegalArgumentException.class, () -> citaService.cancelar(cita.getId(), paciente));
    }

    @Test
    void pacienteSoloCancelaSusCitasYAdminPuedeCancelarCualquierCita() {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(10, 0));

        assertThrows(IllegalArgumentException.class, () -> citaService.cancelar(cita.getId(), otroPaciente));
        citaService.cancelar(cita.getId(), admin);

        assertEquals(Cita.Estado.CANCELADA,
                citaRepository.findById(cita.getId()).orElseThrow().getEstado());
    }

    @Test
    void agendaIncluyeSoloCitasActivasDelRangoYOrdenadas() {
        Cita citaTarde = citaService.crear(paciente, fechaFutura, LocalTime.of(10, 0));
        Cita citaTemprano = citaService.crear(otroPaciente, fechaFutura, LocalTime.of(8, 0));
        citaService.cancelar(citaTarde.getId(), admin);

        List<Cita> citas = citaService.agenda(fechaFutura, fechaFutura);

        assertEquals(1, citas.size());
        assertEquals(citaTemprano.getId(), citas.get(0).getId());
    }
}
