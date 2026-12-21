# Requerimientos: ElectroFit

## 1. Actores del sistema

| Tipo | Actor | Acceso |
| --- | --- | --- |
| Rol autenticado | Administrador | Login con cuenta (tabla `usuario`). Acceso total. |
| Rol autenticado | Profesional | Login con cuenta (tabla `usuario`). Acceso limitado a su agenda y a sus pacientes. Sin acceso a lo contable. |
| Actor externo | Paciente | Sin cuenta. Es una entidad de datos (tabla `paciente`), no un usuario. Se identifica por DNI al reservar y gestiona su turno solo mediante un link con token único. |

El paciente no tiene credenciales, no recibe JWT y no tiene permisos propios. Los permisos de la API se definen solo para Administrador y Profesional. El paciente accede a endpoints públicos (disponibilidad y reserva) y a endpoints de turno protegidos por token.

## 2. Etapas de implementación

Todos los módulos forman parte del alcance del proyecto y se implementan por etapas:

- **MVP:** Agenda / Turnos (calendario visual, reserva pública, reserva manual y bloqueo de horarios), vista básica del panel de Administrador (Agenda y Pacientes) y su soporte mínimo: autenticación, servicios, reglas de agenda, disponibilidad horaria por profesional y alta de pacientes por DNI.
- **Etapas posteriores:** ficha médica, consentimientos, cobros (incluida la integración con Mercado Pago), notificaciones y reportes.

Cada requerimiento funcional indica su etapa: **(MVP)** o **(Posterior)**.

## 3. Requerimientos funcionales

### Agenda / Turnos

- (MVP) Reservar turnos públicamente sin cuenta, con identificación por DNI.
- (MVP) Mostrar la disponibilidad respetando las franjas de atención del profesional, sus bloqueos y la antelación mínima configurada.
- (MVP) Permitir al administrador y al profesional agendar turnos manualmente.
- (MVP) Permitir al administrador y al profesional cambiar el estado de un turno (confirmar, completar o cancelar).
- (MVP) Permitir al administrador y al profesional bloquear horarios. El profesional solo bloquea su propia agenda.
- (MVP) Impedir crear un bloqueo que se superponga con turnos activos sin que antes se reagenden o cancelen.
- (MVP) Permitir cancelar o reagendar un turno mediante link con token único, dentro del plazo configurado por el administrador.
- (MVP) Restringir la frecuencia de reservas por paciente (vía DNI) según la configuración del administrador.
- (MVP) Registrar en el turno el precio del servicio vigente al momento de la reserva.
- (Posterior) Antes de confirmar una reserva, verificar que el paciente tenga ficha médica y consentimiento vigentes.

### Servicios

- (MVP) Permitir al administrador crear, editar y desactivar tipos de servicio (nombre, duración y precio).

### Pacientes

- (MVP) Registrar los datos personales (DNI, nombre, apellido, email y teléfono) al reservar.
- (MVP) Permitir al administrador y al profesional buscar pacientes por DNI, ver su historial de turnos y activarlos o desactivarlos.
- (Posterior) Registrar la ficha médica como instancia versionada (ver sección 4).
- (Posterior) Permitir al administrador configurar dinámicamente los campos de la ficha médica.
- (Posterior) Permitir al profesional editar la ficha médica de sus pacientes.
- (Posterior) Registrar la aceptación de consentimientos versionados. Cada edición del texto crea una versión nueva y las anteriores se conservan.
- (Posterior) No volver a solicitar la ficha a un paciente conocido, salvo renovación marcada por el administrador. En ese caso el paciente completa una nueva instancia y la anterior queda en el historial.

### Cobros

- (Posterior) Registrar señas y pagos asociados a cada turno.
- (Posterior) Mostrar el estado de cuenta (saldado o pendiente) de cada paciente, calculado con el precio registrado en cada turno.
- (Posterior) Restringir el módulo al rol Administrador.
- (Posterior) Integrar Mercado Pago para validar automáticamente la seña.

### Reportes

- (Posterior) Generar estadísticas mensuales de ventas, turnos y ocupación.

### Administración

- (MVP) Configurar las reglas de agenda (antelación, frecuencia y sobreagendamiento).
- (MVP) Configurar la disponibilidad horaria semanal de cada profesional.
- (Posterior) Personalizar la landing pública (información del local, ubicación y actividades).
- (Posterior) Configurar los campos de la ficha médica y los consentimientos.

### Autenticación

- (MVP) Login diferenciado por rol (Administrador o Profesional).
- (MVP) Restricción de acceso a cada módulo según el rol.
- (MVP) Permitir al administrador crear, editar y desactivar usuarios (Administrador y Profesional).

### Notificaciones

- (Posterior) Enviar automáticamente por email la confirmación, el recordatorio, la cancelación o reagenda y el aviso de saldo pendiente.
- Hasta que exista este módulo, el link con token del turno se muestra en pantalla al confirmar la reserva.

## 4. Definiciones funcionales

### Flujo de reserva según la etapa

- **MVP:** elegir servicio → elegir horario disponible → identificarse por DNI y completar los datos personales básicos → confirmar. La reserva no exige ficha médica ni consentimiento.
- **Etapa posterior:** tras identificar al paciente por DNI se agregan dos controles, ficha médica vigente y consentimiento vigente. Si falta alguno (paciente nuevo, renovación marcada por el administrador o nueva versión del consentimiento), el paciente lo completa antes de confirmar.

### Ficha médica: instancia versionada con historial

- Un paciente tiene muchas fichas a lo largo del tiempo y una sola vigente. Cada ficha (`ficha_medica`) es una instancia con número de versión, fecha y usuario que la completó.
- Las respuestas pertenecen a una instancia, no al paciente. Una ficha nueva nunca pisa las respuestas anteriores.
- **Renovación:** cuando el administrador marca "requiere renovación", el paciente completa una nueva instancia en su próxima reserva. Al completarla, la anterior pasa a *reemplazada* y queda como historial consultable.
- **Corrección vs. renovación:** si el profesional corrige un dato de la ficha vigente, se edita esa instancia y se registra quién y cuándo, sin generar versión nueva. Solo la renovación genera una versión nueva.
- **Cambios en el formulario:** el administrador no elimina campos, los desactiva. Las fichas históricas conservan sus respuestas.

### Bloqueo de horarios y disponibilidad

- **Representación:** un bloqueo (`bloqueo_horario`) es un intervalo (inicio, fin y motivo opcional) en el que un profesional no está disponible. Es una excepción puntual sobre su disponibilidad semanal (`disponibilidad_profesional`).
- **Quién bloquea:** el administrador, para cualquier profesional; el profesional, solo para su propia agenda. Para bloquear todo el centro (por ejemplo, un feriado), el administrador crea un bloqueo por profesional.
- **Disponibilidad efectiva:** un horario se ofrece al público solo si (1) cae dentro de una franja de atención del profesional, (2) no se superpone con ningún bloqueo, (3) no supera los turnos simultáneos permitidos de la regla de sobreagendamiento y (4) respeta la antelación mínima.
- **Restricción dura:** ni el sobreagendamiento ni la reserva manual saltean un bloqueo.
- **Conflicto con turnos existentes:** si el intervalo a bloquear contiene turnos activos (pendientes o confirmados), el sistema los informa y exige reagendarlos o cancelarlos antes de crear el bloqueo. No se cancela ningún turno en silencio.
- **Eliminación:** al eliminar un bloqueo, esos horarios vuelven a estar disponibles, porque la disponibilidad se calcula al momento de la consulta.

### Estados del turno

- En el MVP, la reserva se crea directamente en estado Confirmado. Pendiente se usa cuando exista una seña por abonar (etapa posterior).
- Transiciones: Pendiente a Confirmado; Confirmado a Completado; Pendiente o Confirmado a Cancelado. Los turnos Completado y Cancelado no vuelven a modificarse.

## 5. Requerimientos no funcionales

- **Seguridad:** autenticación con JWT para los roles autenticados, contraseñas almacenadas con hash y control de acceso por rol a nivel de API (ej: el profesional no accede a los endpoints de cobros aunque conozca la URL). El acceso del paciente se limita a su turno mediante token único.
- **Usabilidad:** el flujo de reserva pública debe completarse sin fricción desde un dispositivo móvil, dado que la mayoría de los pacientes llegan desde Google Maps.
- **Disponibilidad:** el sistema debe estar accesible de forma continua durante el horario de atención del centro.
- **Escalabilidad del modelo de datos:** la ficha médica debe ampliarse con nuevos campos sin cambiar la estructura de la base de datos ni el código. Los campos son filas (modelo EAV), no columnas.
- **Trazabilidad:** las respuestas de la ficha médica (asociadas a su versión) y las firmas de consentimiento se registran con fecha y, en el caso de la ficha, con el usuario que las modificó. Cada versión de un consentimiento conserva su texto, de modo que cada firma queda asociada al texto exacto que se aceptó.
- **Rendimiento:** las consultas de disponibilidad de agenda, que cruzan franjas, bloqueos y turnos, deben responder sin demoras perceptibles en el flujo de reserva.
- **Mantenibilidad:** backend y frontend desacoplados (API REST y SPA), documentados con Swagger/OpenAPI.

## 6. Alcance y límites

### Inclusiones

Todo lo siguiente forma parte del alcance. La etapa indica cuándo se implementa.

- (MVP) Aplicación web (backend API y frontend SPA).
- (MVP) Autenticación con roles (Administrador y Profesional).
- (MVP) Agenda con reglas configurables de antelación, frecuencia y sobreagendamiento, y bloqueo de horarios.
- (Posterior) Ficha médica dinámica versionada y consentimientos versionados.
- (Posterior) Cobros con registro manual de señas y pagos, e integración con Mercado Pago para validar automáticamente.
- (Posterior) Reportes con estadísticas básicas.
- (Posterior) Notificaciones automáticas por email.
- Documentación técnica (propuesta, modelo de base de datos y diagramas).

### Exclusiones

- Aplicación móvil nativa (el sistema es web responsive).
- Integración con WhatsApp Business API (mejora futura, roadmap v2).
- Soporte multi-tenant (el sistema está pensado para un único centro, arquitectura single-tenant).
- Mantenimiento evolutivo posterior a la entrega del TFI.
- Integraciones con sistemas externos no especificados, como sistemas contables de terceros.

> No confundir **fuera del MVP** (parte del proyecto, se implementa en una etapa posterior) con **exclusiones** (no se implementa en este proyecto).

### Límites

- **Roles:** dos roles autenticados (Administrador y Profesional) y un actor externo sin cuenta (Paciente). No se contempla un rol adicional (ej: recepcionista) en esta primera versión.
- **Arquitectura:** al ser single-tenant, el sistema se limita a dar servicio a un único centro de salud por instancia desplegada. No está diseñado para escalar a múltiples clientes o centros sobre la misma base de datos.
- **Temporal:** el desarrollo se enmarca en el cronograma académico del TFI, con entregas parciales el 30/08 (propuesta y repositorio) y el 27/09 (diseño y módulos). Esto condiciona la profundidad de las funcionalidades.
- **Datos de prueba:** la validación usa datos de prueba y, de ser posible, el caso real del centro de referencia. No se garantiza la migración de datos históricos del sistema actual, que no se considera una fuente confiable por sus fallas conocidas.
