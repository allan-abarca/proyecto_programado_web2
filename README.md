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

## API REST de citas

La API no requiere cookie ni Basic Auth. Para obtener los IDs, consulta las tablas `usuarios` y `citas` como se indica en “Consultar la base de datos”. El servicio busca en la base de datos el perfil del `userId` incluido en la ruta.

### How to use (Postman)

1. Inicia Docker Desktop. En PowerShell, ve a la carpeta del proyecto e inicia MySQL:
   ```powershell
   cd "C:\Users\hagan\IdeaProjects\proyecto_programado_web2"
   docker compose up -d db
   ```
   Puedes confirmar que MySQL está listo con `docker compose ps`.

2. En la misma carpeta, abre otra terminal e inicia la aplicación:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Deja esa terminal abierta mientras haces las peticiones.

3. En una terminal PowerShell, desde la carpeta del proyecto, conéctate a MySQL:
   ```powershell
   docker compose exec db mysql -uclinica -p -Dclinica_dental
   ```
   Cuando aparezca `Enter password:`, escribe `clinica_dev` (no se muestran los caracteres mientras escribes). En el prompt `mysql>`, ejecuta:
   ```sql
   SELECT id, username, tipo FROM usuarios;
   SELECT id, paciente_id, fecha, hora, estado FROM citas;
   ```
   En la primera consulta identifica los IDs de usuarios y perfiles. En la segunda, usa `id` como ID de cita y `paciente_id` como propietario. Escribe `exit` para salir.

4. En Postman usa `http://localhost:8080` como inicio del URL. Para consultar la cita `4` del paciente `2`, selecciona `GET` y solicita:
   ```text
   http://localhost:8080/api/v1/users/2/appointments/4
   ```
   Un paciente solo puede consultar sus propias citas. Para que el administrador consulte una cita de cualquier paciente, usa el ID del administrador en la ruta; por ejemplo:
   ```text
   GET http://localhost:8080/api/v1/users/1/appointments/7
   ```
   Para listar citas, usa el endpoint de colección, sin `appointmentId`, sin barra final y sin Body. El administrador obtiene todas las citas y el paciente solo las propias:
   ```text
   GET http://localhost:8080/api/v1/users/1/appointments
   GET http://localhost:8080/api/v1/users/2/appointments
   ```
   La respuesta del admin incluye citas activas y canceladas, ordenadas por fecha y hora. La respuesta del paciente incluye solo sus citas.

5. Para reprogramar, selecciona `PATCH`, usa el URL con el ID del usuario que solicita y el ID de cita, y en **Body → raw → JSON** envía:
   ```json
   {
     "fecha": "2027-01-15",
     "hora": "15:00"
   }
   ```
   Pacientes solo pueden reprogramar sus citas; un administrador puede reprogramar citas de cualquier paciente. La respuesta exitosa es `204 No Content`.

6. Para cancelar, selecciona `DELETE` y usa el mismo formato de URL. No envíes body. La cancelación conserva la cita en la base de datos con estado `CANCELADA`; la respuesta exitosa es `204 No Content`.

7. Para crear una cita como paciente, selecciona `POST` y usa la ruta del paciente. En **Body → raw → JSON**, envía solo fecha y hora:
   ```text
   POST http://localhost:8080/api/v1/users/2/appointments
   ```
   ```json
   {
     "fecha": "2027-01-18",
     "hora": "15:00"
   }
   ```
   Para que el administrador cree una cita para un paciente, usa el ID del admin en la ruta e incluye `pacienteId`:
   ```text
   POST http://localhost:8080/api/v1/users/1/appointments
   ```
   ```json
   {
     "pacienteId": 2,
     "fecha": "2027-01-19",
     "hora": "15:00"
   }
   ```
   No incluyas `id` ni `estado`: se asignan al guardar. Una creación exitosa responde `201 Created`.

Las fechas deben ser futuras, de lunes a viernes, y la hora debe corresponder a un horario disponible de la clínica. Los IDs de ejemplo (`1`, `2`, `4`, `7`) pueden ser distintos en tu base: reemplázalos por los resultados de tus consultas SQL.

**Alcance de esta API:** permite listar, consultar, crear, reprogramar y cancelar citas. No permite agregar ni eliminar usuarios.

| Método | Endpoint | Resultado |
|---|---|---|
| `POST` | `/api/v1/users/{userId}/appointments` | Crea una cita. Paciente: `{"fecha":"2030-05-06","hora":"09:00"}`. Admin: `{"pacienteId":2,"fecha":"2030-05-06","hora":"09:00"}`. |
| `GET` | `/api/v1/users/{userId}/appointments` | Lista las citas del paciente indicado; para un administrador, lista todas las citas, activas y canceladas. |
| `GET` | `/api/v1/users/{userId}/appointments/{appointmentId}` | Consulta la cita; un recurso que no pertenece al paciente indicado responde `404`. |
| `PATCH` | `/api/v1/users/{userId}/appointments/{appointmentId}` | Reprograma fecha y hora con JSON `{"fecha":"2030-05-06","hora":"09:00"}`. |
| `DELETE` | `/api/v1/users/{userId}/appointments/{appointmentId}` | Cancela la cita conservando su registro e historial. |

Según el perfil encontrado para el `userId` de la ruta, un paciente crea citas para sí mismo enviando `fecha` y `hora`; el ID del paciente se deduce de la ruta. Un administrador puede crear una cita para cualquier paciente y debe enviar también `pacienteId`. No envíes `id` ni `estado`, porque el sistema los asigna (`ACTIVA` al crear). La respuesta exitosa es `201 Created` e incluye la cita creada. El servicio valida fechas, horarios, disponibilidad y estado; una fecha u hora inválida responde `400`, y un horario ocupado o una cita ya cancelada responde `409`. Las operaciones exitosas de modificación y cancelación responden `204` sin contenido. La respuesta de consulta solo incluye el ID del paciente, nunca la entidad de usuario ni su contraseña.

**Limitación importante:** como no hay autenticación, el `userId` del URL no prueba quién envía la solicitud. Un cliente puede cambiarlo por el ID del paciente dueño de una cita o por el de un administrador. Esta comprobación replica el patrón del laboratorio para fines académicos/locales, pero no protege contra suplantación; no expongas la API a terceros ni a Internet.

## Estructura
- `controller/`     AuthController, PacienteController, AdminController, CitaApiController
- `service/`        UsuarioService, CitaService (reglas de negocio)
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
- `CitaApiController` delega consulta, reprogramación y cancelación al `CitaService`; no contiene reglas de negocio.
