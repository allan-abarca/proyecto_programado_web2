package teccr.clinica.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Cita;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.CitaRepository;
import teccr.clinica.repository.UsuarioRepository;
import teccr.clinica.service.CitaService;
import teccr.clinica.service.UsuarioService;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CitaApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
                "apiAdmin", "clave123", "Administración", "api-admin@prueba.com", Usuario.Tipo.ADMIN);
        paciente = usuarioService.registrar(
                "apiPaciente", "clave123", "Paciente API", "api-paciente@prueba.com", Usuario.Tipo.PACIENTE);
        otroPaciente = usuarioService.registrar(
                "apiOtroPaciente", "clave123", "Otro Paciente", "api-otro@prueba.com", Usuario.Tipo.PACIENTE);
        fechaFutura = citaService.proximoDiaHabil(LocalDate.now().plusDays(30));
    }

    @Test
    void apiNoRequiereAutenticacionNiCookie() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(get(ruta(paciente.getId(), cita.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cita.getId()));
    }

    @Test
    void pacientePuedeCrearSuCitaEnviandoSoloFechaYHora() throws Exception {
        mockMvc.perform(post("/api/v1/users/" + paciente.getId() + "/appointments")
                        .contentType("application/json")
                        .content("{\"fecha\":\"" + fechaFutura + "\",\"hora\":\"09:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.pacienteId").value(paciente.getId()))
                .andExpect(jsonPath("$.fecha").value(fechaFutura.toString()))
                .andExpect(jsonPath("$.hora").value("09:00:00"))
                .andExpect(jsonPath("$.estado").value("ACTIVA"));
    }

    @Test
    void adminPuedeCrearUnaCitaParaOtroPaciente() throws Exception {
        mockMvc.perform(post("/api/v1/users/" + admin.getId() + "/appointments")
                        .contentType("application/json")
                        .content("{\"pacienteId\":" + paciente.getId()
                                + ",\"fecha\":\"" + fechaFutura + "\",\"hora\":\"09:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pacienteId").value(paciente.getId()));
    }

    @Test
    void pacienteNoPuedeCrearCitaParaOtroPaciente() throws Exception {
        mockMvc.perform(post("/api/v1/users/" + paciente.getId() + "/appointments")
                        .contentType("application/json")
                        .content("{\"pacienteId\":" + otroPaciente.getId()
                                + ",\"fecha\":\"" + fechaFutura + "\",\"hora\":\"09:00\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(""));

        assertEquals(0, citaRepository.count());
    }

    @Test
    void pacientePuedeConsultarSuCitaSinExponerLaEntidadUsuario() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(get(ruta(paciente.getId(), cita.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cita.getId()))
                .andExpect(jsonPath("$.pacienteId").value(paciente.getId()))
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.paciente").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void consultarConUnUserIdQueNoCorrespondeDevuelve404() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(get(ruta(otroPaciente.getId(), cita.getId())))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    @Test
    void adminPuedeListarTodasLasCitasIncluidasLasCanceladas() throws Exception {
        Cita citaPacienteUno = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));
        Cita citaPacienteDos = citaService.crear(otroPaciente, fechaFutura, LocalTime.of(10, 0));
        citaService.cancelar(citaPacienteDos.getId(), admin);

        mockMvc.perform(get("/api/v1/users/" + admin.getId() + "/appointments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(citaPacienteUno.getId()))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[1].id").value(citaPacienteDos.getId()))
                .andExpect(jsonPath("$[1].estado").value("CANCELADA"));
    }

    @Test
    void pacienteSoloPuedeListarSusCitas() throws Exception {
        Cita citaPropia = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));
        citaService.crear(otroPaciente, fechaFutura, LocalTime.of(10, 0));

        mockMvc.perform(get("/api/v1/users/" + paciente.getId() + "/appointments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(citaPropia.getId()));
    }

    @Test
    void modificarConUnUserIdQueNoCorrespondeDevuelve403SinCambios() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(patch(ruta(otroPaciente.getId(), cita.getId()))
                        .contentType("application/json")
                        .content("{\"fecha\":\"" + fechaFutura.plusDays(1) + "\",\"hora\":\"10:00\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(""));

        mockMvc.perform(delete(ruta(otroPaciente.getId(), cita.getId())))
                .andExpect(status().isForbidden())
                .andExpect(content().string(""));

        Cita sinCambios = citaRepository.findById(cita.getId()).orElseThrow();
        assertEquals(fechaFutura, sinCambios.getFecha());
        assertEquals(LocalTime.of(9, 0), sinCambios.getHora());
        assertEquals(Cita.Estado.ACTIVA, sinCambios.getEstado());
    }

    @Test
    void patchReprogramaSoloAUnaFechaYHoraValidasYDisponibles() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));
        LocalDate nuevaFecha = citaService.proximoDiaHabil(fechaFutura.plusDays(5));

        mockMvc.perform(patch(ruta(paciente.getId(), cita.getId()))
                        .contentType("application/json")
                        .content("{\"fecha\":\"" + nuevaFecha + "\",\"hora\":\"10:00\"}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Cita reprogramada = citaRepository.findById(cita.getId()).orElseThrow();
        assertEquals(nuevaFecha, reprogramada.getFecha());
        assertEquals(LocalTime.of(10, 0), reprogramada.getHora());
    }

    @Test
    void patchRechazaHorarioInvalidoYSinCambiarLaCita() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(patch(ruta(paciente.getId(), cita.getId()))
                        .contentType("application/json")
                        .content("{\"fecha\":\"" + fechaFutura + "\",\"hora\":\"12:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(""));

        Cita sinCambios = citaRepository.findById(cita.getId()).orElseThrow();
        assertEquals(fechaFutura, sinCambios.getFecha());
        assertEquals(LocalTime.of(9, 0), sinCambios.getHora());
    }

    @Test
    void adminPuedeCancelarPorElPacienteSinEliminarElRegistro() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));

        mockMvc.perform(delete(ruta(admin.getId(), cita.getId())))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Cita conservada = citaRepository.findById(cita.getId()).orElseThrow();
        assertEquals(Cita.Estado.CANCELADA, conservada.getEstado());
    }

    @Test
    void patchRechazaUnHorarioOcupado() throws Exception {
        Cita cita = citaService.crear(paciente, fechaFutura, LocalTime.of(9, 0));
        citaService.crear(otroPaciente, fechaFutura, LocalTime.of(10, 0));

        mockMvc.perform(patch(ruta(paciente.getId(), cita.getId()))
                        .contentType("application/json")
                        .content("{\"fecha\":\"" + fechaFutura + "\",\"hora\":\"10:00\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().string(""));

        Cita sinCambios = citaRepository.findById(cita.getId()).orElseThrow();
        assertEquals(fechaFutura, sinCambios.getFecha());
        assertEquals(LocalTime.of(9, 0), sinCambios.getHora());
    }

    private String ruta(Long userId, Long appointmentId) {
        return "/api/v1/users/" + userId + "/appointments/" + appointmentId;
    }

}
