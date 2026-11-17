# Módulos Funcionales — ElectroFit

Los módulos están enumerados en el orden en que conviene construirlos: cada uno depende de que el anterior ya esté funcionando. Esto no es necesariamente el orden en que se le presenta al usuario final, sino el orden de desarrollo.

Todos los módulos forman parte del alcance del proyecto, pero se implementan por etapas. El **MVP** se acota a Agenda / Turnos y al soporte mínimo que necesita; ficha médica, consentimientos, cobros, notificaciones y reportes se desarrollan en **etapas posteriores**. Los módulos 3 y 4 son parciales: una parte entra en el MVP y otra queda para después.

## Resumen

| # | Módulo | Prioridad | Etapa | Depende de |
|---|---|---|---|---|
| 1 | Autenticación | Alta | MVP | — |
| 2 | Servicios | Alta | MVP | Autenticación |
| 3 | Administración / Configuración | Alta | MVP (reglas y disponibilidad) / Posterior (ficha, consentimientos, landing) | Autenticación |
| 4 | Pacientes | Alta | MVP (alta por DNI) / Posterior (ficha y consentimientos) | Autenticación; para ficha y consentimientos, Administración / Configuración |
| 5 | Agenda / Turnos | Alta | MVP (validación de ficha y consentimiento: Posterior) | Servicios, Administración/Configuración, Pacientes |
| 6 | Cobros / Cuentas | Media | Posterior | Agenda / Turnos |
| 7 | Notificaciones | Baja | Posterior | Agenda / Turnos |
| 8 | Reportes | Baja | Posterior | Agenda / Turnos, Cobros / Cuentas |

## Actores

- **Roles autenticados:** Administrador y Profesional (tienen cuenta y login).
- **Actor externo: Paciente:** no tiene cuenta ni se autentica. Es una entidad de datos que se identifica por DNI y gestiona su turno mediante un link con token. No es un rol del sistema.

---

## 1. Autenticación
**Descripción funcional:** login con email/password para Admin y Profesional (JWT), middleware de autorización por rol en cada endpoint. No hay registro público — los usuarios los crea el propio Admin desde su panel. El paciente no se autentica: no pasa por este módulo.

**Prioridad:** Alta — bloqueante, todo el resto del sistema depende de saber quién opera y con qué rol.

**Etapa:** MVP

**Depende de:** —

**Roles que lo usan:** Administrador, Profesional

---

## 2. Servicios
**Descripción funcional:** ABM de tipos de servicio (nombre, duración en minutos, precio, activo/inactivo). Es la entidad base que consume Agenda/Turnos y Administración/Configuración (reglas de agenda por servicio).

**Prioridad:** Alta — sin servicios definidos no se puede crear ningún turno.

**Etapa:** MVP

**Depende de:** Autenticación (solo Admin accede)

**Roles que lo usan:** Administrador

---

## 3. Administración / Configuración
**Descripción funcional:**
- *MVP:* ABM de reglas de agenda (antelación mínima, frecuencia por DNI, sobreagendamiento — global o por servicio) y disponibilidad horaria semanal configurable por profesional.
- *Posterior:* ABM de campos de ficha médica dinámica (con sus opciones si son de tipo Opción Múltiple; los campos se desactivan, no se borran), ABM de consentimientos (el texto legal, versionado automático al editar) y personalización de la landing pública.

**Prioridad:** Alta — define las reglas que Agenda va a consumir; sin esto no hay qué mostrar ni qué validar. La parte de ficha y consentimientos es necesaria recién cuando se implemente la admisión clínica.

**Etapa:** MVP (reglas de agenda y disponibilidad) / Posterior (ficha médica, consentimientos, landing)

**Depende de:** Autenticación

**Roles que lo usan:** Administrador

---

## 4. Pacientes
**Descripción funcional:**
- *MVP:* alta de paciente por DNI (sin necesidad de cuenta), con datos personales (nombre, apellido, email, teléfono), búsqueda por DNI, y vista de historial de turnos del paciente.
- *Posterior:* ficha médica dinámica **versionada** (renderizada según los campos definidos en Administración). Cada paciente tiene una ficha vigente y un historial de fichas anteriores; cuando el admin marca "requiere renovación", el paciente completa una nueva instancia y la anterior queda como historial. El profesional puede corregir la ficha vigente (queda registrado quién y cuándo). También: firma del consentimiento vigente (guarda la versión firmada) y marcado de "requiere renovación de ficha" por parte de Admin/Profesional.

**Prioridad:** Alta — la Agenda necesita que el paciente exista (identificado por DNI) para poder reservar. La ficha médica y los consentimientos tienen prioridad Media y se incorporan en etapas posteriores.

**Etapa:** MVP (alta por DNI e historial de turnos) / Posterior (ficha médica y consentimientos)

**Depende de:** Autenticación (MVP). Administración / Configuración (para usar los campos de ficha y el consentimiento ya definidos, en la etapa posterior).

**Roles que lo usan:** Administrador, Profesional. El **actor externo Paciente** aporta sus datos al reservar, pero no opera este módulo.

---

## 5. Agenda / Turnos
**Descripción funcional:** calendario visual (vista completa para Admin, vista acotada a lo propio para Profesional), reserva pública sin login (identificación por DNI, aplicación de reglas de antelación/frecuencia según la disponibilidad del profesional y sus bloqueos), reserva manual por Admin/Profesional, **bloqueo de horarios** (Admin sobre cualquier profesional, Profesional sobre su propia agenda), cancelación y reagenda vía link con token único, y cambios de estado del turno (Pendiente → Confirmado → Completado / Cancelado).

*Bloqueo de horarios:* se representa con `bloqueo_horario` (profesional, intervalo de fecha/hora y motivo opcional) como excepción sobre la disponibilidad semanal. Un horario se ofrece solo si está dentro de una franja de atención, no se superpone con un bloqueo, respeta la regla de sobreagendamiento y la antelación mínima. El bloqueo es una restricción dura (ni el sobreagendamiento ni la reserva manual lo saltean). Si el intervalo a bloquear contiene turnos activos, el sistema lista los conflictos y exige reagendarlos o cancelarlos antes de crear el bloqueo.

*Admisión clínica (Posterior):* cuando los módulos de ficha médica y consentimientos estén implementados, la reserva pública validará antes de confirmar que el paciente tenga ficha médica vigente y consentimiento vigente firmado; si falta alguno, se le pide completarlo. **Hasta entonces la reserva no los exige.**

**Prioridad:** Alta — es el módulo core del sistema, el que resuelve el problema principal planteado en la propuesta.

**Etapa:** MVP

**Depende de:** Servicios, Administración/Configuración, Pacientes

**Roles que lo usan:** Administrador, Profesional. El **actor externo Paciente** reserva y gestiona su turno por token, sin cuenta.

---

## 6. Cobros / Cuentas
**Descripción funcional:** registro de seña o pago completo asociado a un turno (exclusivo Admin), estado de cuenta por paciente (precio del servicio vs. pagos confirmados), historial de pagos por paciente. La integración con Mercado Pago para la validación automática de la seña se incorpora después del registro manual.

**Prioridad:** Media — importante para el alcance del proyecto, pero el flujo de reserva y agenda puede probarse de punta a punta sin este módulo activo.

**Etapa:** Posterior

**Depende de:** Agenda / Turnos (un pago siempre está atado a un turno ya creado)

**Roles que lo usan:** Administrador

---

## 7. Notificaciones
**Descripción funcional:** email automático al confirmar una reserva (con el link/token de gestión), email de recordatorio antes del turno, y email al cancelar o reagendar. Hasta que este módulo exista, el link con token se muestra en pantalla al confirmar la reserva.

**Prioridad:** Baja — mejora la experiencia y reduce ausentismo, pero el sistema funciona operativamente sin notificaciones automáticas (se podría avisar manualmente en una primera versión).

**Etapa:** Posterior

**Depende de:** Agenda / Turnos (necesita eventos reales sobre los que enganchar el envío)

**Roles que lo usan:** Administrador (configuración de plantillas si aplica). El **actor externo Paciente** es el receptor de los emails.

---

## 8. Reportes
**Descripción funcional:** estadísticas de turnos por período y estado, ocupación por profesional/servicio, ventas totales y señas pendientes de cobro.

**Prioridad:** Baja — es el módulo más postergable si el tiempo de desarrollo se acorta, ya que necesita que Agenda y Cobros ya tengan datos reales para tener sentido.

**Etapa:** Posterior

**Depende de:** Agenda / Turnos, Cobros / Cuentas

**Roles que lo usan:** Administrador
