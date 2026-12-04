package teccr.clinica.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import teccr.clinica.data.Cita;
import teccr.clinica.service.CitaService;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}")
public class CitaApiController {

    private final CitaService citaService;

    public CitaApiController(CitaService citaService) {
        this.citaService = citaService;
    }

    @PostMapping("/appointments")
    public ResponseEntity<CitaResponse> crear(
            @PathVariable Long userId,
            @RequestBody CrearCitaRequest solicitud) {
        CitaService.ResultadoApi resultado = citaService.crearParaApi(
                userId,
                solicitud == null ? null : solicitud.pacienteId(),
                solicitud == null ? null : solicitud.fecha(),
                solicitud == null ? null : solicitud.hora());
        if (resultado.estado() == CitaService.EstadoApi.OK) {
            Cita cita = resultado.cita();
            URI location = URI.create("/api/v1/users/" + userId + "/appointments/" + cita.getId());
            return ResponseEntity.created(location).body(CitaResponse.desde(cita));
        }
        return switch (resultado.estado()) {
            case NO_ENCONTRADA -> ResponseEntity.notFound().build();
            case PROHIBIDA -> ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            case INVALIDA -> ResponseEntity.badRequest().build();
            case CONFLICTO -> ResponseEntity.status(HttpStatus.CONFLICT).build();
            case OK -> throw new IllegalStateException("El resultado exitoso debe devolver la cita creada.");
        };
    }

    @GetMapping("/appointments")
    public ResponseEntity<List<CitaResponse>> listar(@PathVariable Long userId) {
        return citaService.listarParaApi(userId)
                .map(citas -> ResponseEntity.ok(citas.stream().map(CitaResponse::desde).toList()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/appointments/{appointmentId}")
    public ResponseEntity<CitaResponse> obtener(
            @PathVariable Long userId,
            @PathVariable Long appointmentId) {
        return citaService.buscarParaApi(userId, appointmentId)
                .map(cita -> ResponseEntity.ok(CitaResponse.desde(cita)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/appointments/{appointmentId}")
    public ResponseEntity<Void> reprogramar(
            @PathVariable Long userId,
            @PathVariable Long appointmentId,
            @RequestBody ReprogramarCitaRequest solicitud) {
        CitaService.ResultadoApi resultado = citaService.reprogramarParaApi(
                userId, appointmentId,
                solicitud == null ? null : solicitud.fecha(),
                solicitud == null ? null : solicitud.hora());
        return respuestaDeMutacion(resultado);
    }

    @DeleteMapping("/appointments/{appointmentId}")
    public ResponseEntity<Void> cancelar(
            @PathVariable Long userId,
            @PathVariable Long appointmentId) {
        return respuestaDeMutacion(citaService.cancelarParaApi(userId, appointmentId));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Void> conflictoDePersistencia() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    private ResponseEntity<Void> respuestaDeMutacion(CitaService.ResultadoApi resultado) {
        return switch (resultado.estado()) {
            case OK -> ResponseEntity.noContent().build();
            case NO_ENCONTRADA -> ResponseEntity.notFound().build();
            case PROHIBIDA -> ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            case INVALIDA -> ResponseEntity.badRequest().build();
            case CONFLICTO -> ResponseEntity.status(HttpStatus.CONFLICT).build();
        };
    }

    public record ReprogramarCitaRequest(LocalDate fecha, LocalTime hora) {
    }

    public record CrearCitaRequest(Long pacienteId, LocalDate fecha, LocalTime hora) {
    }

    public record CitaResponse(Long id, Long pacienteId, LocalDate fecha, LocalTime hora, Cita.Estado estado) {
        private static CitaResponse desde(Cita cita) {
            return new CitaResponse(
                    cita.getId(), cita.getPaciente().getId(), cita.getFecha(), cita.getHora(), cita.getEstado());
        }
    }
}
