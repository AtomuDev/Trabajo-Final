# Propuesta: ElectroFit

## 1. Alcance del proyecto

ElectroFit digitaliza la gestión de turnos, pacientes y cobros de un centro de kinesiología. El alcance comprende las funcionalidades y entregables necesarios para ese objetivo, tanto funcionales (qué hace el sistema) como no funcionales (cómo lo hace). Se implementa por etapas, empezando por la Agenda (MVP).

| Pregunta | Respuesta |
| --- | --- |
| ¿Qué problema resuelve? | La gestión manual y desordenada de turnos, cobros y admisión de pacientes, sin control de saldos ni filtro de admisión médica. |
| ¿Qué funcionalidades tendrá? | Agenda con reglas configurables y bloqueo de horarios, ficha médica dinámica con historial, consentimientos versionados, control de cobros, reportes y notificaciones. Detalle en [`02-requerimientos.md`](02-requerimientos.md). |
| ¿Qué se entrega? | Aplicación web funcional (backend y frontend desplegados), documentación técnica y repositorio con el código fuente versionado. |

## 2. Problema

En un centro de kinesiología, cada turno involucra tres dimensiones a la vez:

- **Operativa:** ¿hay lugar en la agenda?
- **Clínica:** ¿la persona puede acceder al tratamiento sin evaluación previa?
- **Contable:** ¿el turno está pagado, señado o pendiente?

En el centro tomado como caso real, estas dimensiones se gestionan con planillas, WhatsApp o un sistema desarrollado con IA que presenta fallas conocidas. Ninguna de esas herramientas las resuelve en conjunto. Los problemas concretos son:

- **Descontrol de la agenda:** sin antelación mínima, un paciente puede reservar o cancelar a último momento y dejar un hueco imposible de reasignar. Sin límite de frecuencia, un mismo paciente puede acaparar turnos en perjuicio de otros.
- **Falta de trazabilidad contable:** no hay un registro sistemático de quién pagó, quién señó y quién tiene saldo pendiente. El administrador lleva el control de memoria o en planillas paralelas, con riesgo de errores y de ingresos no cobrados.
- **Ausencia de filtro de admisión clínica:** no se exige una ficha médica (antecedentes, lesiones previas, contraindicaciones) antes de iniciar el tratamiento. Si se hace, depende de que el profesional lo recuerde en el turno.
- **Falta de consentimiento formal registrado:** no hay forma de demostrar qué versión del consentimiento informado aceptó cada paciente.
- **Fricción para el paciente:** la mayoría de los pacientes nuevos llegan desde Google Maps y esperan reservar en el momento, sin crear una cuenta. Los controles anteriores no pueden agregar fricción a ese flujo.

En síntesis, el problema no es la falta de una agenda digital: es que no existe un sistema que integre agenda, filtro clínico y control contable en un único flujo, adaptado a un centro de salud.

## 3. Solución propuesta

ElectroFit integra las tres dimensiones bajo reglas que el propio centro configura sin depender de un desarrollador.

| Problema | Respuesta de ElectroFit |
| --- | --- |
| Descontrol de agenda | Antelación mínima configurable y límite de frecuencia de reservas por paciente (vía DNI). |
| Falta de trazabilidad contable | Registro centralizado de señas, pagos y saldos por paciente, con visibilidad del estado financiero en todo momento. |
| Ausencia de filtro clínico | Ficha médica configurable, obligatoria antes de la primera reserva, con historial de versiones y mantenimiento por el profesional (etapa posterior al MVP). |
| Falta de consentimiento formal | Consentimientos versionados: cada firma queda asociada a la versión exacta del texto aceptado. |
| Fricción del paciente | Reserva sin cuenta, identificado solo por DNI. La ficha médica no se solicita de nuevo a un paciente conocido. |

**Decisión de diseño:** el proyecto parte de un caso real (el centro de un integrante del equipo, que ya intentó resolver el problema con un sistema generado con IA) y no de una necesidad hipotética. Cada funcionalidad se justifica con un problema concreto y verificable.

## 4. Roles y actores

**Roles autenticados** (con cuenta y login):

| Rol | Alcance |
| --- | --- |
| Administrador | Acceso total: agenda completa, bloqueos de cualquier profesional, pacientes y configuración. En etapas posteriores, cobros y reportes. |
| Profesional | "Admin limitado": gestiona solo su agenda (turnos asignados y bloqueos propios). Puede ver y editar la ficha médica de sus pacientes (etapa posterior). Sin acceso a lo contable. |

**Actor externo (sin cuenta):**

| Actor | Alcance |
| --- | --- |
| Paciente | Es una entidad de datos (tabla `paciente`), no un usuario. Se identifica por DNI al reservar. Recibe un link con token único para consultar, cancelar o reagendar su turno dentro del plazo permitido (por email desde el módulo de Notificaciones; en el MVP se muestra en pantalla). |

**Decisiones de diseño:**

- El paciente no tiene cuenta porque llega desde Google Maps buscando reservar rápido. El link con token cumple la función de acceso a su turno sin un login (patrón de "guest checkout" usado por plataformas como Doctoralia o Booksy).
- El profesional se modela como un admin con permisos recortados, no como un rol distinto: comparte la mayoría de las acciones y solo difiere en el alcance de lo que puede ver y modificar.

## 5. Flujo del administrador

Los pasos marcados *(Posterior)* no forman parte del MVP.

1. Login y acceso al dashboard.
2. Consulta de la agenda del día o la semana en calendario.
3. Acciones disponibles: bloquear un horario (si hay turnos en ese intervalo, debe resolverlos antes), agendar un turno manual o revisar el detalle de un turno (datos del paciente, servicio y, *(Posterior)*, estado de pago).
4. *(Posterior)* Registro de seña o pago recibido y actualización del estado de cuenta del paciente.
5. Consulta de Pacientes: historial y estado activo/inactivo. *(Posterior)* Ficha médica vigente e historial de versiones.
6. *(Posterior)* Consulta de Reportes con las métricas del mes.
7. Configuración, desde Administración, de reglas y disponibilidad por profesional (antelación, frecuencia, sobreagendamiento). *(Posterior)* Campos de ficha médica y consentimientos.

El orden sigue el día a día del administrador: primero lo inmediato (agenda), luego lo operativo (pagos y pacientes) y por último lo estratégico (reportes y configuración). También sirve para priorizar qué pantallas optimizar primero.

## 6. Flujo del paciente

### Camino A: reserva de turno (paciente nuevo o recurrente)

1. Encuentra el local en Maps y entra al link de reserva.
2. Ve la landing pública: información del local, actividades y ubicación.
3. Elige "Reservar turno".
4. Elige el servicio (precio y duración visibles).
5. Ve la disponibilidad, según las reglas configuradas por el administrador.
6. Ingresa su DNI y el sistema verifica si ya existe como paciente:
   - **MVP:** si es nuevo, completa sus datos personales; si es conocido, confirma sus datos de contacto. No se pide ficha médica ni consentimiento.
   - **Etapa posterior (admisión clínica):**
     - Nuevo: datos personales, ficha médica y consentimiento.
     - Conocido, sin renovación pendiente: solo confirma sus datos de contacto.
     - Conocido, con renovación marcada por el administrador: completa una nueva ficha (nueva versión, la anterior queda en el historial) y vuelve a firmar el consentimiento si cambió.
7. *(Posterior)* Indica o confirma la seña, según la configuración del administrador.
8. Confirma el turno y ve el detalle con su link con token (MVP). *(Posterior)* Recibe además un email con el detalle y el link.

### Camino B: paciente con turno reservado

1. Abre el link con token.
2. Ve el detalle del turno.
3. Cancela o reagenda a otro horario disponible, si está dentro del plazo. La reagenda aplica las mismas reglas de agenda que una reserva nueva.

**Decisión de diseño:** el chequeo por DNI evita pedir la ficha médica en cada reserva. Solo se vuelve a pedir si el administrador marca una renovación (por ejemplo, una vez al año), lo que reduce la fricción sin perder el control clínico.
