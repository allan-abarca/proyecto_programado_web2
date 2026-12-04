# Requerimientos y reglas de negocio

## Contexto

El sistema permite que los pacientes de una clínica odontológica privada soliciten y cancelen citas, y que el personal administrativo consulte la agenda y gestione citas. La aplicación separa las solicitudes web en controladores (`Controller`) y aplica las reglas del dominio en servicios (`Service`).

## Perfiles y usuarios

- El sistema reconoce dos perfiles: `PACIENTE` y `ADMIN`.
- Las personas pueden registrarse desde la aplicación únicamente como pacientes. El registro público no permite elegir ni obtener el perfil administrativo.
- Para registrarse se requiere nombre, correo con formato válido, nombre de usuario y contraseña.
- El nombre de usuario debe tener al menos tres caracteres, no puede estar vacío y debe ser único sin distinguir mayúsculas de minúsculas.
- La contraseña debe tener al menos cuatro caracteres y no puede estar vacía.
- Las contraseñas se almacenan con hash; el sistema nunca las guarda en texto plano.
- Cada usuario inicia sesión con sus propias credenciales. Un inicio de sesión con datos vacíos o incorrectos se rechaza.
- En las vistas web, los pacientes pueden consultar y gestionar únicamente sus propias citas.
- En las vistas web, el personal administrativo puede consultar la agenda y crear o cancelar citas para cualquier paciente.
- Las rutas y operaciones se autorizan según el perfil; no basta con ocultar opciones en la interfaz.

## Citas

- Toda cita pertenece a un usuario con perfil de paciente y contiene fecha, hora y estado.
- Los estados posibles son `ACTIVA` y `CANCELADA`.
- Solo se puede crear una cita para una fecha y hora futuras.
- Una cita activa ocupa su horario. No puede haber dos citas activas en la misma fecha y hora.
- El servicio debe volver a validar la disponibilidad al guardar la cita; no debe confiar únicamente en los horarios que se mostraron previamente al usuario.
- Un paciente puede cancelar solo sus propias citas activas. El personal administrativo puede cancelar cualquier cita activa.
- En la API REST, un paciente crea citas para sí mismo y el ID del paciente se obtiene del usuario indicado en la ruta; el personal administrativo puede crearlas para cualquier paciente indicando su `pacienteId`. El ID de la cita y su estado inicial (`ACTIVA`) se asignan en el servidor.
- En la API REST, un paciente puede listar sus propias citas y un administrador puede listar todas las citas, tanto activas como canceladas, ordenadas por fecha y hora.
- En la API REST, una cita activa puede reprogramarse o cancelarse indicando el `userId` en la ruta, sin cookie ni Basic Auth. El servicio carga ese usuario y su perfil desde la base de datos: un paciente solo puede operar citas asociadas a su ID y el personal administrativo puede operar cualquiera. La nueva fecha y hora deben cumplir las mismas reglas de futuro, días hábiles, horario de atención y disponibilidad que una cita nueva.
- No se permite cancelar una cita inexistente o ya cancelada.
- La cancelación conserva el registro y cambia su estado a `CANCELADA`; así el horario vuelve a estar disponible y se mantiene el historial del paciente.
- La agenda administrativa muestra las citas activas. El paciente puede consultar también sus citas canceladas.

## Horarios y disponibilidad

- Para esta versión, la clínica atiende de lunes a viernes; no ofrece citas durante fines de semana.
- El horario de atención asumido es de 8:00 a 17:00, con una hora de almuerzo de 12:00 a 13:00.
- Las citas duran una hora y pueden iniciar a las 8:00, 9:00, 10:00, 11:00, 13:00, 14:00, 15:00 o 16:00.
- No se ofrecen citas para fechas pasadas ni para horas que ya transcurrieron en el día actual.
- Los horarios disponibles se calculan para una fecha y excluyen los ocupados por citas activas.
- Una cita cancelada libera su horario para que otro paciente pueda reservarlo.
- Si la fecha, la hora o el horario no son válidos o ya no están disponibles al intentar guardar, la operación se rechaza y se informa el motivo.

## Agenda

- Solo el personal administrativo puede consultar la agenda.
- La agenda ofrece una vista diaria y una vista semanal de lunes a viernes.
- La consulta incluye las fechas seleccionadas, en forma inclusiva, y presenta las citas activas ordenadas por fecha y hora.
- Cada cita de la agenda identifica al paciente, la fecha y la hora.

## Responsabilidades de las capas

- Los controladores reciben las solicitudes, validan los datos de entrada del formulario, llaman al servicio correspondiente y convierten el resultado en una vista o mensaje para el usuario.
- Los servicios aplican y vuelven a comprobar las reglas del dominio, incluso si los datos no provienen de la interfaz web.
- Los controladores no deben implementar reglas de disponibilidad, autorización de cancelación o asignación de perfiles.
- Los errores esperados de negocio se comunican con mensajes comprensibles; no se registra una operación que incumple una regla.
- En la API REST, el servicio comprueba el rol del usuario que se obtiene desde el ID indicado en la ruta y la propiedad de la cita; el controlador solo traduce el resultado a un código HTTP. Si un paciente indicado en la ruta no es dueño de la cita, la consulta responde `404` y la reprogramación o cancelación `403` sin modificarla. Los datos inválidos responden `400` y una operación incompatible con el estado o disponibilidad `409`.
- La API devuelve DTOs limitados a los datos necesarios y no serializa entidades JPA ni credenciales.

## Supuestos y alcance de esta versión

- Los días y horarios indicados son supuestos iniciales de la clínica y están definidos en el servicio; pueden cambiar si el negocio establece otro horario.
- Cada horario admite una sola cita activa.
- No se especifica una regla de unicidad para el correo electrónico.
- Los usuarios y las citas se almacenan en MySQL mediante repositorios Spring Data JPA. Al crear un volumen nuevo, MySQL ejecuta el script `docker/mysql/init/01-schema.sql` para crear el esquema.
- La base de datos refuerza la regla de que solo puede existir una cita activa por fecha y hora, incluso ante solicitudes simultáneas.
- Las pruebas automatizadas usan H2 aislado y no alteran los datos de MySQL.
- La API REST no autentica al cliente; únicamente usa el `userId` de la ruta para determinar el perfil y las reglas de propiedad. Ese ID puede cambiarse y no demuestra la identidad del solicitante. Se conserva así por simplicidad y para fines académicos/locales; no debe exponerse a terceros ni a Internet.
