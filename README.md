# Clínica Dental - Sistema de gestión de citas

Spring Boot 4.0.10 · Java 21 · Thymeleaf · Maven

## Ejecutar la aplicación con Docker y MySQL

Requisitos: Git, Docker Desktop con Docker Compose y Java 21. La aplicación Spring Boot corre en tu computadora; Docker ejecuta MySQL.

### Primera vez

Abre PowerShell en la carpeta raíz del proyecto (donde están `compose.yaml` y `mvnw.cmd`). Si acabas de clonar el proyecto, primero entra a esa carpeta, por ejemplo:
```powershell
cd "C:\ruta\al\proyecto_programado_web2"
```

Inicia MySQL:
```powershell
docker compose up -d db
```

Espera hasta que el servicio `db` aparezca como `healthy`:
```powershell
docker compose ps
```

En esa misma carpeta, inicia Spring Boot:
```powershell
.\mvnw.cmd spring-boot:run
```

Cuando la terminal muestre que la aplicación inició, abre http://localhost:8080.

Al crear una base nueva, MySQL ejecuta `docker/mysql/init/01-schema.sql` y crea las tablas. La aplicación usa JPA para validar el esquema y guardar los datos. Usuarios y citas se guardan en MySQL dentro del volumen Docker `clinica_mysql_data`, no en archivos del proyecto. El script de inicialización se ejecuta solo cuando MySQL crea el directorio de datos por primera vez; un volumen existente conserva sus datos y no vuelve a ejecutar el script.

### Inicios posteriores

Si detuviste MySQL, vuelve a iniciarlo desde la raíz del proyecto:
```powershell
docker compose up -d db
```

Cuando esté `healthy`, arranca la aplicación en otra terminal:
```powershell
.\mvnw.cmd spring-boot:run
```

Las cuentas de demostración se crean cuando la tabla de usuarios está vacía:
| Perfil | Usuario | Contraseña |
|---|---|---|
| Administrador | `admin` | `admin123` |
| Paciente | `paciente1` | `1234` |
| Paciente | `paciente2` | `1234` |

También se pueden registrar pacientes desde el formulario de registro. Las contraseñas se guardan con hash BCrypt. Para desactivar la carga de datos de demostración, define `SEED_DEMO_DATA=false`.

### Consultar la base de datos

Desde PowerShell, en la raíz del proyecto:
```powershell
docker compose exec db mysql -uclinica -p -Dclinica_dental
```

Cuando lo solicite, escribe la contraseña local `clinica_dev`. Ya dentro de MySQL puedes consultar:
```sql
SHOW TABLES;
SELECT id, username, nombre, email, tipo FROM usuarios;
SELECT id, paciente_id, fecha, hora, estado FROM citas;
```

Escribe `exit` para salir de MySQL.

### Detener servicios y datos

Para detener la aplicación, presiona `Ctrl+C` en la terminal donde corre Spring Boot. Para detener MySQL y conservar los datos:
```powershell
docker compose down
```

Para volver a iniciar, usa los comandos de “Inicios posteriores”. **El siguiente comando elimina la base y todos sus datos**, y solo debe usarse para empezar completamente desde cero:
```powershell
docker compose down -v
```

### Configuración local

Las credenciales del `compose.yaml` son exclusivamente para desarrollo local. Se pueden cambiar con las variables de entorno `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` y `MYSQL_ROOT_PASSWORD`. Para la aplicación ejecutada localmente, configura los mismos `DB_NAME`, `DB_USERNAME` y `DB_PASSWORD`; también acepta `DB_HOST`, `DB_PORT` y `DB_URL`. No usar los valores de ejemplo en un entorno real.

### Pruebas

Las pruebas usan una base H2 aislada y no requieren Docker:
```powershell
.\mvnw.cmd test
```

## Estructura
- `controller/`  AuthController, PacienteController, AdminController
- `service/`     UsuarioService, CitaService (reglas de negocio)
- `repository/`  Repositorios Spring Data JPA
- `data/`        Usuario y Cita (entidades JPA), RegistroForm
- `interceptor/` AuthenticationInterceptor (sesión + perfil por ruta)
- `docker/mysql/init/`  Script SQL que MySQL ejecuta al inicializar una base nueva
- `templates/`   home, login, registro, paciente/*, admin/*, fragments/layout

## Contrato con la capa de reglas de negocio / persistencia
Los controladores usan estos métodos públicos de los servicios:

- `UsuarioService`: `autenticar`, `existeUsername`, `registrar`, `listarPacientes`, `buscarPorId`
- `CitaService`: `horariosDisponibles(fecha)`, `crear(paciente, fecha, hora)`,
  `cancelar(citaId, solicitante)`, `citasDePaciente(paciente)`, `agenda(desde, hasta)`
  (`crear` y `cancelar` lanzan `IllegalArgumentException` con mensaje para el usuario)
