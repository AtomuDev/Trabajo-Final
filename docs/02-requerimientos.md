# Requerimientos — ElectroFit

## Actores del sistema

El sistema distingue entre **roles autenticados** (tienen cuenta, login y permisos) y un **actor externo** (no tiene cuenta ni se autentica):

| Tipo | Actor | Acceso |
|---|---|---|
| Rol autenticado | **Administrador** | Login con cuenta (tabla `usuario`). Acceso total |
| Rol autenticado | **Profesional** | Login con cuenta (tabla `usuario`). Acceso limitado a su propia agenda y a sus pacientes. Sin acceso a lo contable |
| Actor externo | **Paciente** | Sin cuenta. Es una **entidad de datos** (tabla `paciente`), no un usuario. Se identifica por DNI al reservar y gestiona su turno únicamente mediante un link con token único |

El paciente no tiene credenciales, no recibe JWT y no tiene permisos propios sobre el sistema. Los permisos de la API se definen solo para Administrador y Profesional; el paciente accede a endpoints públicos (disponibilidad, reserva) y a endpoints de turno protegidos por token.

## Etapas de implementación

Todos los módulos descriptos en este documento forman parte del alcance del proyecto. Se implementan por etapas:

- **MVP:** Agenda / Turnos (con reserva pública, reserva manual y bloqueo de horarios) y el soporte mínimo que necesita: autenticación, servicios, reglas de agenda, disponibilidad horaria por profesional y alta de pacientes por DNI.
- **Etapas posteriores:** ficha médica, consentimientos, cobros (incluida la integración con Mercado Pago), notificaciones y reportes.

Cada requerimiento funcional indica su etapa: **(MVP)** o **(Posterior)**.

## Requerimientos Funcionales

Lo que el sistema **hace**, organizado por módulo:

### Agenda / Turnos
- (MVP) Permitir reservar turnos públicamente sin necesidad de cuenta (identificación por DNI)
- (MVP) Mostrar disponibilidad respetando las franjas de atención del profesional, sus bloqueos de horario y las reglas de antelación mínima configuradas por el admin
- (MVP) Permitir al admin/profesional agendar turnos manualmente
- (MVP) Permitir al admin y al profesional bloquear horarios (ver definición funcional más abajo). El profesional solo puede bloquear su propia agenda
- (MVP) Impedir crear un bloqueo que se superponga con turnos activos sin que antes se reagenden o cancelen
- (MVP) Permitir cancelar/reagendar un turno mediante link con token único
- (MVP) Restringir la frecuencia de reservas por paciente (vía DNI) según configuración del admin
- (Posterior) Antes de confirmar una reserva, verificar que el paciente tenga ficha médica vigente y el consentimiento vigente firmado

### Servicios
- (MVP) Permitir al admin dar de alta, editar y desactivar tipos de servicio (nombre, duración, precio)

### Pacientes
- (MVP) Registrar los datos personales del paciente (DNI, nombre, apellido, email, teléfono) al momento de la reserva
- (Posterior) Registrar la ficha médica del paciente como una **instancia versionada** (ver definición funcional más abajo)
- (Posterior) Permitir que el admin configure dinámicamente los campos de la ficha médica
- (Posterior) Permitir que el profesional edite la ficha médica de sus pacientes
- (Posterior) Registrar la aceptación de consentimientos, versionados
- (Posterior) Evitar solicitar nuevamente la ficha médica a un paciente ya conocido, salvo que el admin marque renovación; en ese caso el paciente completa una nueva instancia y la anterior queda en el historial

### Cobros
- (Posterior) Registrar señas y pagos asociados a cada turno
- (Posterior) Mostrar el estado de cuenta (saldado/pendiente) de cada paciente
- (Posterior) Restringir el acceso a este módulo únicamente al rol Administrador
- (Posterior) Integración con Mercado Pago para la validación automática del pago de la seña

### Reportes
- (Posterior) Generar estadísticas de ventas, turnos y ocupación mensual

### Administración
- (MVP) Permitir configurar las reglas de agenda (antelación, frecuencia, sobreagendamiento)
- (MVP) Permitir configurar la disponibilidad horaria semanal de cada profesional
- (Posterior) Permitir personalizar la landing pública (información del local, ubicación, actividades)
- (Posterior) Permitir configurar los campos de la ficha médica y los consentimientos

### Autenticación
- (MVP) Permitir el login diferenciado por rol (Administrador / Profesional)
- (MVP) Restringir el acceso a cada módulo según el rol autenticado

### Notificaciones
- (Posterior) Enviar automáticamente un email de confirmación, recordatorio, cancelación/reagenda y aviso de saldo pendiente
- Hasta que este módulo exista (MVP), el link con token del turno se muestra en pantalla al confirmar la reserva.

## Definiciones funcionales

### Flujo de reserva según la etapa

- **MVP:** elegir servicio → elegir horario disponible → identificarse por DNI y completar datos personales básicos → confirmar. La reserva **no exige** ficha médica ni consentimiento.
- **Etapa posterior:** después de identificar al paciente por DNI se agregan dos controles: **ficha médica vigente** y **consentimiento vigente**. Si falta alguno (paciente nuevo, renovación marcada por el admin, o nueva versión del consentimiento), el paciente lo completa antes de confirmar.

Ficha médica y consentimiento forman parte del alcance, pero no condicionan la reserva hasta que esos módulos se implementen.

### Ficha médica: instancia versionada con historial

- Un paciente tiene **muchas fichas a lo largo del tiempo y una sola vigente**. Cada ficha es una instancia (`ficha_medica`) con número de versión, fecha y quién la completó.
- Las respuestas pertenecen a una instancia de ficha, no directamente al paciente. Una ficha nueva **nunca pisa** las respuestas anteriores.
- **Renovación:** cuando el admin marca "requiere renovación", en la próxima reserva el paciente completa una nueva instancia. Al completarla, la anterior pasa a *reemplazada* y queda como historial consultable.
- **Corrección vs. renovación:** si el profesional corrige un dato de la ficha vigente, se edita esa instancia y queda registrado quién y cuándo (no genera versión nueva). Solo la renovación genera una versión nueva.
- **Cambios en el formulario:** el admin no elimina campos de la ficha, los **desactiva**. Las fichas históricas conservan sus respuestas.

### Bloqueo de horarios y disponibilidad

- **Representación:** un bloqueo (`bloqueo_horario`) es un intervalo (fecha/hora de inicio y fin, motivo opcional) en el que un profesional **no está disponible**. Es una excepción puntual sobre su disponibilidad semanal (`disponibilidad_profesional`).
- **Quién bloquea:** el admin, para cualquier profesional; el profesional, solo para su propia agenda. Para bloquear a todo el centro (ej. feriado) el admin crea un bloqueo por profesional.
- **Disponibilidad efectiva:** un horario se ofrece al público solo si (1) cae dentro de una franja de atención del profesional, (2) no se superpone con ningún bloqueo, (3) no supera los turnos simultáneos permitidos por la regla de sobreagendamiento y (4) respeta la antelación mínima.
- **El bloqueo es una restricción dura:** ni el sobreagendamiento ni la reserva manual del admin/profesional lo saltean.
- **Conflicto con turnos existentes:** si el intervalo a bloquear contiene turnos activos (pendientes o confirmados), el sistema informa cuáles son y exige reagendarlos o cancelarlos antes de crear el bloqueo. No se cancelan turnos en silencio.
- **Eliminar un bloqueo** vuelve a dejar disponibles esos horarios, porque la disponibilidad se calcula al momento de la consulta.

## Requerimientos No Funcionales

Lo que define **cómo** el sistema cumple esas funciones:

- **Seguridad:** autenticación mediante JWT para los roles autenticados, contraseñas almacenadas con hash, control de acceso por rol a nivel de API (ej. el profesional no puede acceder a los endpoints de cobros aunque conozca la URL). El acceso del paciente se limita a su propio turno mediante token único
- **Usabilidad:** el flujo de reserva pública debe poder completarse sin fricción desde un dispositivo móvil, dado que la mayoría de los pacientes llegan desde Google Maps
- **Disponibilidad:** el sistema debe estar accesible de forma continua durante el horario de atención del centro
- **Escalabilidad del modelo de datos:** la ficha médica debe poder ampliarse (nuevos campos) sin requerir cambios en la estructura de la base de datos ni en el código: los campos son filas (modelo EAV), no columnas
- **Trazabilidad:** las respuestas de ficha médica (asociadas a su versión de ficha) y las firmas de consentimiento deben quedar registradas con fecha y, en el caso de la ficha médica, con el usuario que las modificó
- **Rendimiento:** las consultas de disponibilidad de agenda (que cruzan franjas, bloqueos y turnos) deben responder en tiempos aceptables para no generar demoras perceptibles en el flujo de reserva
- **Mantenibilidad:** backend y frontend desacoplados (API REST + SPA), documentados con Swagger/OpenAPI, para facilitar su mantenimiento posterior

## Alcance y Límites del Proyecto

### Inclusiones (qué SÍ forma parte del proyecto)

Todo lo siguiente forma parte del alcance; la etapa indica cuándo se implementa:

- (MVP) Desarrollo de una aplicación web (backend API + frontend SPA)
- (MVP) Módulo de autenticación con roles (Administrador / Profesional)
- (MVP) Módulo de agenda con reglas configurables de antelación, frecuencia y sobreagendamiento, y bloqueo de horarios
- (Posterior) Módulo de ficha médica dinámica (versionada) y consentimientos versionados
- (Posterior) Módulo de cobros con registro manual de señas y pagos, e integración con Mercado Pago para validar automáticamente la seña
- (Posterior) Módulo de reportes con estadísticas básicas
- (Posterior) Notificaciones automáticas por email
- Documentación técnica (propuesta, modelo de base de datos, diagramas)

### Exclusiones (qué NO forma parte del proyecto)

- Desarrollo de aplicación móvil nativa (el sistema es web, responsive)
- Integración con WhatsApp Business API — queda como mejora futura (roadmap v2)
- Soporte multi-tenant (el sistema está pensado para un único centro, arquitectura single-tenant)
- Mantenimiento evolutivo posterior a la entrega del TFI
- Integraciones con sistemas externos no especificados (ej. sistemas contables de terceros)

> No confundir **fuera del MVP** (parte del proyecto, se implementa en una etapa posterior) con **exclusiones** (no se implementa en este proyecto).

### Límites del proyecto

- **Límite de usuarios/roles:** el sistema contempla únicamente dos roles autenticados (Administrador y Profesional) y un actor externo sin cuenta (Paciente). No se contempla un rol adicional (ej. recepcionista) en esta primera versión.
- **Límite de arquitectura:** al ser single-tenant, el sistema se limita a dar servicio a un único centro de salud por instancia desplegada; no está diseñado para escalar a múltiples clientes/centros sobre la misma base de datos.
- **Límite temporal:** el desarrollo se enmarca en el cronograma académico del TFI, con entregas parciales el 30/08 (propuesta y repositorio) y el 27/09 (diseño y módulos), lo cual condiciona la profundidad de las funcionalidades a lo que sea viable implementar en ese plazo.
- **Límite de datos de prueba:** el sistema se validará con datos de prueba y, de ser posible, con el caso real del centro de kinesiología de referencia, pero no se garantiza una migración de datos históricos reales del sistema actual del centro (dado que ese sistema tiene fallas conocidas y no se define como fuente confiable).
