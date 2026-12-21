# Módulos funcionales: ElectroFit

Los módulos están enumerados en orden de desarrollo: cada uno depende de que el anterior esté funcionando. Este no es necesariamente el orden en que se presentan al usuario final.

Todos los módulos forman parte del alcance y se implementan por etapas. El **MVP** se acota a Agenda / Turnos y su soporte mínimo. Los módulos 3 y 4 son parciales: una parte entra en el MVP y otra queda para una etapa posterior.

## Resumen

| # | Módulo | Descripción breve | Prioridad | Etapa | Depende de | Roles |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Autenticación | Login con email y password (JWT) y autorización por rol | Alta | MVP | Ninguno | Administrador, Profesional |
| 2 | Servicios | ABM de tipos de servicio | Alta | MVP | Autenticación | Administrador |
| 3 | Administración / Configuración | Reglas de agenda y disponibilidad por profesional (MVP); campos de ficha, consentimientos y landing (Posterior) | Alta | MVP / Posterior | Autenticación | Administrador |
| 4 | Pacientes | Alta por DNI e historial de turnos (MVP); ficha médica versionada y consentimientos (Posterior) | Alta | MVP / Posterior | Autenticación; Administración (para ficha y consentimientos) | Administrador, Profesional |
| 5 | Agenda / Turnos | Calendario, reserva pública y manual, bloqueo de horarios, cancelación y reagenda por token | Alta | MVP | Servicios, Administración, Pacientes | Administrador, Profesional |
| 6 | Cobros / Cuentas | Señas, pagos y estado de cuenta por paciente; Mercado Pago | Media | Posterior | Agenda / Turnos | Administrador |
| 7 | Notificaciones | Emails de confirmación, recordatorio y cancelación o reagenda | Baja | Posterior | Agenda / Turnos | Administrador (plantillas) |
| 8 | Reportes | Estadísticas de turnos, ocupación y ventas | Baja | Posterior | Agenda / Turnos, Cobros | Administrador |

El **Paciente** es un actor externo sin cuenta (entidad de datos identificada por DNI), no un rol del sistema. Aporta sus datos al reservar y gestiona su turno mediante un link con token. No opera ningún módulo directamente.

## Detalle por módulo

### 1. Autenticación

Login con email y password para Administrador y Profesional, con JWT y middleware de autorización por rol en cada endpoint. No hay registro público: los usuarios los crea el Administrador desde su panel. El paciente no pasa por este módulo.

Prioridad Alta: es bloqueante, todo el sistema depende de saber quién opera y con qué rol.

### 2. Servicios

ABM de tipos de servicio (nombre, duración en minutos, precio, activo o inactivo). Es la entidad base que consumen Agenda / Turnos y las reglas de agenda por servicio.

Prioridad Alta: sin servicios definidos no se puede crear ningún turno.

### 3. Administración / Configuración

- **MVP:** reglas de agenda (antelación mínima, frecuencia por DNI y sobreagendamiento, globales o por servicio) y disponibilidad horaria semanal por profesional.
- **Posterior:** campos de la ficha médica dinámica (con sus opciones si son de tipo Opción Múltiple; se desactivan, no se borran), consentimientos (texto legal; cada edición crea una versión nueva y conserva las anteriores) y personalización de la landing pública.

Prioridad Alta: define las reglas que consume Agenda. Sin esto no hay qué mostrar ni qué validar. La parte de ficha y consentimientos se necesita recién con la admisión clínica.

### 4. Pacientes

- **MVP:** alta por DNI sin cuenta, con datos personales (nombre, apellido, email y teléfono), búsqueda por DNI e historial de turnos.
- **Posterior:** ficha médica dinámica versionada, renderizada según los campos definidos en Administración. Cada paciente tiene una ficha vigente y un historial de fichas anteriores. Cuando el administrador marca "requiere renovación", el paciente completa una nueva instancia y la anterior queda en el historial. El profesional puede corregir la ficha vigente, con registro de quién y cuándo. Incluye también la firma del consentimiento vigente (se guarda la versión firmada) y el marcado de renovación por parte del Administrador o el Profesional.

Prioridad Alta para el alta por DNI, porque la Agenda necesita que el paciente exista. Ficha médica y consentimientos tienen prioridad Media y se incorporan en etapas posteriores.

### 5. Agenda / Turnos

Calendario visual (completo para el Administrador, acotado a lo propio para el Profesional), reserva pública sin login (identificación por DNI, con reglas de antelación y frecuencia aplicadas sobre la disponibilidad y los bloqueos del profesional), reserva manual, **bloqueo de horarios**, cancelación y reagenda vía link con token único (dentro del plazo configurado), y cambios de estado del turno (Pendiente, Confirmado, Completado o Cancelado).

*Bloqueo de horarios:* se representa con `bloqueo_horario` (profesional, intervalo y motivo opcional) como excepción sobre la disponibilidad semanal. Un horario se ofrece solo si está dentro de una franja de atención, no se superpone con un bloqueo, respeta el sobreagendamiento y cumple la antelación mínima. El bloqueo es una restricción dura: ni el sobreagendamiento ni la reserva manual lo saltean. Si el intervalo contiene turnos activos, el sistema lista los conflictos y exige reagendarlos o cancelarlos antes de crear el bloqueo.

*Admisión clínica (Posterior):* la reserva pública validará ficha médica y consentimiento vigentes antes de confirmar y, si falta alguno, pedirá completarlo. Hasta entonces la reserva no los exige.

Prioridad Alta: es el módulo core, el que resuelve el problema principal de la propuesta.

### 6. Cobros / Cuentas

Registro de seña o pago completo asociado a un turno (la carga manual es exclusiva del Administrador), estado de cuenta por paciente (precio registrado en cada turno frente a pagos confirmados) e historial de pagos. La integración con Mercado Pago para validar la seña se incorpora después del registro manual; en ese caso el pago queda registrado sin usuario cargador y con la referencia de la operación.

Prioridad Media: el flujo de reserva y agenda se puede probar de punta a punta sin este módulo.

### 7. Notificaciones

Email automático al confirmar una reserva (con el link de gestión), recordatorio previo al turno y aviso de cancelación o reagenda. Hasta que exista el módulo, el link con token se muestra en pantalla al confirmar.

Prioridad Baja: mejora la experiencia y reduce el ausentismo, pero el sistema funciona sin él (el aviso puede hacerse manualmente).

### 8. Reportes

Estadísticas de turnos por período y estado, ocupación por profesional o servicio, ventas totales y señas pendientes de cobro.

Prioridad Baja: es el módulo más postergable, ya que necesita datos reales de Agenda y Cobros para tener sentido.
