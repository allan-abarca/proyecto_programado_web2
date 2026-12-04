package teccr.clinica.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import teccr.clinica.data.Cita;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {
    boolean existsByFechaAndHoraAndEstado(LocalDate fecha, LocalTime hora, Cita.Estado estado);

    boolean existsByFechaAndHoraAndEstadoAndIdNot(
            LocalDate fecha, LocalTime hora, Cita.Estado estado, Long id);

    List<Cita> findAllByOrderByFechaAscHoraAsc();

    List<Cita> findAllByPacienteIdOrderByFechaAscHoraAsc(Long pacienteId);

    List<Cita> findAllByEstadoAndFechaBetweenOrderByFechaAscHoraAsc(
            Cita.Estado estado, LocalDate desde, LocalDate hasta);
}
