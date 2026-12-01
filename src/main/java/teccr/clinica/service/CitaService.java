package teccr.clinica.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Cita;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.CitaRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de citas y disponibilidad de la clínica.
 */
@Service
public class CitaService {

    private static final List<LocalTime> HORARIOS = List.of(
            LocalTime.of(8, 0), LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0),
            LocalTime.of(13, 0), LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0));

    private final CitaRepository citaRepository;
    private final UsuarioService usuarioService;

    public CitaService(CitaRepository citaRepository, UsuarioService usuarioService) {
        this.citaRepository = citaRepository;
        this.usuarioService = usuarioService;
    }

    public List<LocalTime> horariosDelDia() {
        return HORARIOS;
    }

    public boolean esDiaHabil(LocalDate fecha) {
        if (fecha == null) {
            return false;
        }
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY;
    }

    public LocalDate proximoDiaHabil(LocalDate desde) {
        LocalDate fecha = desde;
        while (!esDiaHabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    @Transactional(readOnly = true)
    public boolean estaDisponible(LocalDate fecha, LocalTime hora) {
        return esDiaHabil(fecha)
                && HORARIOS.contains(hora)
                && !citaRepository.existsByFechaAndHoraAndEstado(fecha, hora, Cita.Estado.ACTIVA);
    }

    @Transactional(readOnly = true)
    public List<LocalTime> horariosDisponibles(LocalDate fecha) {
        if (fecha == null || fecha.isBefore(LocalDate.now()) || !esDiaHabil(fecha)) {
            return List.of();
        }
        return HORARIOS.stream()
                .filter(hora -> estaDisponible(fecha, hora))
                .filter(hora -> !fecha.equals(LocalDate.now()) || hora.isAfter(LocalTime.now()))
                .toList();
    }

    /**
     * Crea una cita validando el paciente, la fecha y la disponibilidad.
     * @throws IllegalArgumentException con un mensaje apto para mostrar al usuario
     */
    @Transactional
    public Cita crear(Usuario paciente, LocalDate fecha, LocalTime hora) {
        Usuario pacienteValido = paciente == null || paciente.getId() == null
                ? null
                : usuarioService.buscarPorId(paciente.getId())
                        .filter(usuario -> usuario.getTipo() == Usuario.Tipo.PACIENTE)
                        .orElse(null);
        if (pacienteValido == null || paciente.getTipo() != Usuario.Tipo.PACIENTE) {
            throw new IllegalArgumentException("La cita debe estar asociada a un paciente válido.");
        }
        if (fecha == null || hora == null) {
            throw new IllegalArgumentException("Debe indicar la fecha y la hora de la cita.");
        }
        if (fecha.isBefore(LocalDate.now()) || (fecha.equals(LocalDate.now()) && !hora.isAfter(LocalTime.now()))) {
            throw new IllegalArgumentException("La fecha y hora de la cita deben ser futuras.");
        }
        if (!esDiaHabil(fecha) || !HORARIOS.contains(hora)) {
            throw new IllegalArgumentException("La clínica no atiende en ese día u horario.");
        }
        if (!estaDisponible(fecha, hora)) {
            throw new IllegalArgumentException("Ese horario ya está ocupado. Elija otro horario.");
        }

        Cita cita = new Cita(null, pacienteValido, fecha, hora, Cita.Estado.ACTIVA);
        try {
            return citaRepository.saveAndFlush(cita);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("Ese horario ya está ocupado. Elija otro horario.", e);
        }
    }

    /**
     * Cancela una cita. Un paciente solo puede cancelar las suyas; el administrador cualquiera.
     */
    @Transactional
    public void cancelar(Long citaId, Usuario solicitante) {
        Cita cita = Optional.ofNullable(citaId)
                .flatMap(citaRepository::findById)
                .orElseThrow(() -> new IllegalArgumentException("La cita no existe."));
        if (solicitante == null) {
            throw new IllegalArgumentException("Debe iniciar sesión para cancelar una cita.");
        }
        boolean esAdmin = solicitante.getTipo() == Usuario.Tipo.ADMIN;
        if (!esAdmin && solicitante.getTipo() != Usuario.Tipo.PACIENTE) {
            throw new IllegalArgumentException("El perfil no tiene permiso para cancelar citas.");
        }
        if (!esAdmin && !cita.getPaciente().getId().equals(solicitante.getId())) {
            throw new IllegalArgumentException("Solo puede cancelar sus propias citas.");
        }
        if (cita.getEstado() == Cita.Estado.CANCELADA) {
            throw new IllegalArgumentException("La cita ya está cancelada.");
        }
        cita.setEstado(Cita.Estado.CANCELADA);
        citaRepository.save(cita);
    }

    @Transactional(readOnly = true)
    public List<Cita> citasDePaciente(Usuario paciente) {
        if (paciente == null || paciente.getId() == null) {
            return List.of();
        }
        return citaRepository.findAllByPacienteIdOrderByFechaAscHoraAsc(paciente.getId());
    }

    @Transactional(readOnly = true)
    public List<Cita> agenda(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            return List.of();
        }
        return citaRepository.findAllByEstadoAndFechaBetweenOrderByFechaAscHoraAsc(
                Cita.Estado.ACTIVA, desde, hasta);
    }
}
