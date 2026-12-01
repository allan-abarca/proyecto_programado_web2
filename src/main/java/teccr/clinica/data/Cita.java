package teccr.clinica.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Cita asociada a un paciente, con fecha y hora definidas.
 * Una cita CANCELADA libera su horario.
 */
@Entity
@Table(name = "citas", indexes = {
        @Index(name = "idx_citas_paciente_fecha_hora", columnList = "paciente_id, fecha, hora"),
        @Index(name = "idx_citas_estado_fecha_hora", columnList = "estado, fecha, hora")
})
@Getter
@Setter
@NoArgsConstructor
public class Cita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Usuario paciente;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    public Cita(Long id, Usuario paciente, LocalDate fecha, LocalTime hora, Estado estado) {
        this.id = id;
        this.paciente = paciente;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
    }

    public enum Estado {
        ACTIVA,
        CANCELADA
    }
}
