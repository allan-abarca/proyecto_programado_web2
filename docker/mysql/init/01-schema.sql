CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) COLLATE utf8mb4_0900_ai_ci NOT NULL,
    password VARCHAR(100) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE citas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    paciente_id BIGINT NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    estado VARCHAR(20) NOT NULL,
    horario_activo VARCHAR(32)
        GENERATED ALWAYS AS (
            CASE WHEN estado = 'ACTIVA' THEN CONCAT(fecha, ' ', hora) ELSE NULL END
        ) STORED,
    PRIMARY KEY (id),
    CONSTRAINT uk_citas_horario_activo UNIQUE (horario_activo),
    CONSTRAINT fk_citas_paciente FOREIGN KEY (paciente_id) REFERENCES usuarios (id),
    INDEX idx_citas_paciente_fecha_hora (paciente_id, fecha, hora),
    INDEX idx_citas_estado_fecha_hora (estado, fecha, hora)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
