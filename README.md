# ElectroFit

Sistema de gestión de turnos, pacientes y cobros para centros de kinesiología.

Trabajo Final Integrador — Tecnicatura Universitaria en Programación (UTN), a distancia.

---

## 📋 1. Problema y Justificación

### ¿Qué problema se busca resolver?

Un centro de kinesiología es, en esencia, un negocio de servicios de salud con una particularidad: cada turno involucra al mismo tiempo una cuestión **operativa** (¿hay lugar en la agenda?), una cuestión **clínica** (¿esta persona puede acceder al tratamiento sin evaluación previa?) y una cuestión **contable** (¿está pagado, señado o pendiente?). Hoy, en el centro que tomamos como caso real, estas tres dimensiones se gestionan de forma manual o con herramientas que no fueron pensadas para resolver las tres juntas — planillas, WhatsApp, o un sistema desarrollado con IA que presenta fallas conocidas. Esto deriva en problemas concretos y recurrentes:

- **Descontrol de la agenda:** sin reglas automáticas de antelación mínima, un paciente puede reservar (o cancelar) a último momento, dejando un espacio muerto que ya no se puede reasignar. Sin reglas de frecuencia, un mismo paciente puede acaparar múltiples turnos en poco tiempo, perjudicando a otros pacientes.
- **Falta de trazabilidad contable:** no existe un registro sistemático de quién pagó, quién señó y quién quedó con saldo pendiente. Esto obliga al administrador a llevar el control "de memoria" o en planillas paralelas, con el consiguiente riesgo de errores, pérdida de ingresos no cobrados, y falta de visibilidad financiera del negocio.
- **Ausencia de un filtro de admisión clínica:** al tratarse de un centro de salud, no cualquier persona puede iniciar un tratamiento sin antes completar una ficha médica básica (antecedentes, lesiones previas, contraindicaciones). Hoy ese paso, si se hace, depende de que el profesional se acuerde de pedirlo manualmente en el momento del turno — no está sistematizado.
- **Falta de consentimiento formal registrado:** en un entorno de salud, contar con un consentimiento informado firmado (y poder demostrar cuál versión del mismo aceptó cada paciente) es una práctica esperable, y hoy no existe un mecanismo que lo garantice.
- **Fricción para el paciente:** al mismo tiempo, el sistema no puede resolver estos controles a costa de hacerle la vida difícil al paciente. La mayoría de los pacientes nuevos llegan buscando el centro en Google Maps y esperan poder reservar en el momento, sin fricciones como crear una cuenta — un problema de UX que cualquier solución debe resolver junto con los problemas operativos.

En síntesis: el problema no es únicamente "no hay una agenda digital", sino que **no existe un sistema que integre control de agenda, filtro clínico y control contable en un mismo flujo**, adaptado a las particularidades de un centro de salud.

### Por qué ElectroFit

ElectroFit no busca ser un calendario más ni una alternativa genérica a Google Calendar o a gestionar turnos por redes sociales — busca ser la herramienta que integra las tres dimensiones del problema (agenda, admisión clínica y cobros) bajo reglas que el propio centro puede configurar sin depender de un desarrollador. Todo lo que sigue forma parte del alcance del proyecto; el sistema se construye por etapas, empezando por la agenda (ver [sección 6](#-6-alcance-del-proyecto)):

- **Resuelve el descontrol de agenda** exigiendo antelación mínima configurable y limitando la frecuencia de reservas por paciente (vía DNI), evitando tanto las reservas de último momento como el acaparamiento de turnos.
- **Resuelve la falta de trazabilidad contable** centralizando el registro de señas, pagos y saldos por paciente, dándole al administrador visibilidad real del estado financiero del centro en cualquier momento.
- **Resuelve la ausencia de filtro clínico** incorporando una ficha médica configurable como paso obligatorio antes de la primera reserva (etapa posterior al MVP), con historial de versiones, y permitiendo que el profesional la mantenga actualizada.
- **Resuelve la falta de consentimiento formal** mediante un sistema de consentimientos versionados, donde cada firma queda asociada a la versión exacta del texto que el paciente aceptó — algo que ni una planilla ni un WhatsApp pueden garantizar.
- **Resuelve la fricción del paciente nuevo** permitiendo reservar sin necesidad de cuenta, identificándose solo con DNI, y (desde la etapa de admisión clínica) evitando pedirle de nuevo la ficha médica si ya es un paciente conocido.

> **Por qué lo pensamos así:** partimos de un caso real —el centro de un compañero del equipo, que además ya cuenta con un sistema desarrollado con IA pero con fallas conocidas— en lugar de partir de una necesidad hipotética. Esto nos permite justificar cada funcionalidad con un problema concreto y verificable, no con una suposición genérica de "todo centro de salud necesita un sistema de turnos". Frente a un jurado o tutor, esta base empírica es lo que le da peso real a la propuesta: no estamos resolviendo un problema inventado, sino uno que ya existe y que incluso ya se intentó resolver una vez sin éxito completo.

Ver detalle completo en [`docs/01-propuesta.md`](docs/01-propuesta.md).

---

## 👥 2. Roles y Actores

El sistema distingue entre **roles autenticados** (tienen cuenta, login y permisos) y un **actor externo** (el paciente, que no tiene cuenta ni se autentica).

### Roles autenticados (tabla `usuario`)

| Rol | Acceso | Descripción |
|---|---|---|
| **Administrador** | Login con cuenta | Acceso total: agenda completa, bloqueos de cualquier profesional, pacientes, configuración del sistema y, en etapas posteriores, cobros y reportes |
| **Profesional** | Login con cuenta | Acceso limitado a su propia agenda y a sus propios bloqueos. Puede ver y editar la ficha médica de sus pacientes (etapa posterior), pero no tiene acceso a la parte contable (cobros, pagos, saldos) |

### Actor externo (tabla `paciente`)

| Actor | Acceso | Descripción |
|---|---|---|
| **Actor externo: Paciente** | Sin cuenta, sin autenticación | Se identifica por DNI al reservar. Gestiona su turno mediante un link con token único. No tiene permisos sobre el sistema ni acceso a datos de otros pacientes |

> **Aclaración de modelo:** el paciente es una **entidad de datos** (tabla `paciente`, identificada por DNI), no un usuario del sistema: no tiene credenciales, no recibe JWT y no figura en la tabla `usuario`. Los permisos de la API se definen solo para Administrador y Profesional; el paciente accede a endpoints públicos (disponibilidad, reserva) y a endpoints de turno protegidos por token. Cuando completa su ficha médica (etapa posterior) lo hace como carga de datos dentro del flujo de reserva, no como una acción con permisos propios.

---

## 🧩 3. Módulos principales

Orden de desarrollo y etapa de cada módulo:

| # | Módulo | Descripción | Etapa |
|---|---|---|---|
| 1 | **Autenticación** | Login con rol (admin / profesional) | MVP |
| 2 | **Servicios** | ABM de tipos de servicio (nombre, duración, precio) | MVP |
| 3 | **Administración / Configuración** | Reglas de agenda y disponibilidad horaria por profesional (MVP); campos de ficha médica, consentimientos y landing pública (posterior) | MVP / Posterior |
| 4 | **Pacientes** | Alta por DNI, datos personales e historial de turnos (MVP); ficha médica versionada y consentimientos (posterior) | MVP / Posterior |
| 5 | **Agenda / Turnos** | Calendario visual, reserva pública y manual, bloqueo de horarios, reglas de antelación/frecuencia/sobreagendamiento, cancelación vía token | MVP |
| 6 | **Cobros / Cuentas** | Registro de seña y pago, estado de cuenta por paciente (exclusivo del Administrador), integración con Mercado Pago | Posterior |
| 7 | **Notificaciones** | Email automático (WhatsApp planificado como mejora futura) | Posterior |
| 8 | **Reportes** | Estadísticas de ventas, turnos y ocupación | Posterior |

Detalle completo en [`docs/03-modulos.md`](docs/03-modulos.md).

---

## ✅ 4. Requerimientos Funcionales (resumen)

| Requerimiento | Etapa |
|---|---|
| Reserva pública de turnos sin cuenta, identificando al paciente por DNI | MVP |
| Reglas configurables de antelación mínima, frecuencia y sobreagendamiento | MVP |
| Bloqueo de horarios por parte del admin y del profesional (ver 4.2) | MVP |
| Reserva manual y calendario visual para admin/profesional | MVP |
| Cancelación/reagenda del turno por el paciente mediante link con token | MVP |
| Login con roles diferenciados (Administrador / Profesional) | MVP |
| Ficha médica dinámica configurable por el admin, editable por el profesional, con historial de versiones (ver 4.1) | Posterior |
| Verificación de ficha médica vigente y consentimiento vigente antes de confirmar la reserva | Posterior |
| Consentimientos versionados con registro de qué versión firmó cada paciente | Posterior |
| Registro de señas/pagos y estado de cuenta por paciente, exclusivo del rol Administrador | Posterior |
| Integración con Mercado Pago para validar automáticamente la seña | Posterior |
| Notificaciones automáticas por email | Posterior |
| Reportes de ventas, turnos y ocupación | Posterior |

> **Flujo de reserva según la etapa.** En el **MVP**: elegir servicio → elegir horario disponible → identificarse por DNI y completar datos básicos → confirmar. La reserva **no exige** ficha médica ni consentimiento. En la **etapa posterior**, después de identificar al paciente se agregan la verificación de **ficha médica vigente** y de **consentimiento vigente**: si falta alguno, el paciente lo completa antes de confirmar.

### 4.1 Definición funcional: ficha médica (instancia versionada)

- Un paciente tiene **muchas fichas a lo largo del tiempo y una sola vigente**. Cada ficha es una instancia con número de versión, fecha y quién la completó. Las respuestas pertenecen a la instancia, no directamente al paciente, así que una ficha nueva nunca pisa las anteriores.
- **Renovación:** cuando el admin marca "requiere renovación", en la próxima reserva el paciente completa una nueva instancia; la anterior pasa a *reemplazada* y queda como historial.
- **Corrección vs. renovación:** si el profesional corrige un dato de la ficha vigente, se edita esa instancia con registro de quién y cuándo (no genera versión). Solo la renovación genera una versión nueva.
- **Campos:** el admin no los borra, los desactiva, para que las fichas históricas conserven sus respuestas.

### 4.2 Definición funcional: bloqueo de horarios

- Un **bloqueo** (`bloqueo_horario`) es un intervalo de fecha/hora en el que un profesional **no está disponible**. Es una excepción puntual sobre su disponibilidad semanal (`disponibilidad_profesional`).
- **Quién bloquea:** el admin, para cualquier profesional; el profesional, solo su propia agenda.
- **Disponibilidad efectiva:** un horario se ofrece solo si (1) cae dentro de una franja de atención del profesional, (2) no se superpone con ningún bloqueo, (3) no supera los turnos simultáneos que permite la regla de sobreagendamiento y (4) respeta la antelación mínima.
- **El bloqueo es una restricción dura:** ni el sobreagendamiento ni la reserva manual lo saltean.
- **Si el intervalo contiene turnos activos**, el sistema informa los conflictos y exige reagendarlos o cancelarlos antes de crear el bloqueo; no cancela nada en silencio.

Detalle completo en [`docs/02-requerimientos.md`](docs/02-requerimientos.md).

## ⚙️ 5. Requerimientos No Funcionales (resumen)

- **Seguridad:** JWT para Administrador y Profesional, contraseñas hasheadas, control de acceso por rol a nivel de API. El acceso del paciente se limita a su turno mediante token único
- **Usabilidad:** flujo de reserva optimizado para mobile (la mayoría de los pacientes llegan desde Google Maps)
- **Disponibilidad:** accesible de forma continua durante el horario de atención
- **Escalabilidad del modelo de datos:** la ficha médica se puede ampliar sin tocar código ni la estructura de la base de datos (los campos son filas, no columnas)
- **Trazabilidad:** respuestas médicas (asociadas a su versión de ficha) y firmas de consentimiento quedan registradas con fecha y usuario
- **Rendimiento:** consultas de disponibilidad con tiempos de respuesta aceptables
- **Mantenibilidad:** backend y frontend desacoplados, documentados con Swagger/OpenAPI

Detalle completo en [`docs/02-requerimientos.md`](docs/02-requerimientos.md).

---

## 📐 6. Alcance del Proyecto

### Alcance proyectado

El sistema completo comprende **agenda, servicios, pacientes, ficha médica, consentimientos, cobros, notificaciones y reportes**, con autenticación por roles. Todo esto forma parte del alcance del proyecto; lo que cambia es **en qué etapa se implementa** cada módulo (ver más abajo).

### Inclusiones

- (MVP) Aplicación web (backend API + frontend SPA)
- (MVP) Módulo de autenticación con roles
- (MVP) Agenda con reglas configurables y bloqueo de horarios
- (Posterior) Ficha médica dinámica (versionada) y consentimientos versionados
- (Posterior) Cobros con registro de señas y pagos, e integración con Mercado Pago para la validación automática de la seña
- (Posterior) Reportes con estadísticas básicas
- (Posterior) Notificaciones automáticas por email
- Documentación técnica completa

### Exclusiones

- Aplicación móvil nativa (el sistema es web responsive)
- Integración con WhatsApp Business API — queda como mejora futura (roadmap v2)
- Soporte multi-tenant — arquitectura single-tenant, un único centro por instancia
- Mantenimiento evolutivo posterior a la entrega del TFI
- Integraciones con sistemas externos no especificados

> No confundir **fuera del MVP** (forma parte del proyecto y se implementa en una etapa posterior) con **exclusiones** (no se implementa en este proyecto).

### Límites del proyecto

- **Usuarios/roles:** solo dos roles autenticados (Administrador y Profesional) más el paciente como actor externo sin cuenta. No se contempla un rol adicional (ej. recepcionista) en esta versión.
- **Arquitectura:** single-tenant — una instancia sirve a un único centro de salud.
- **Temporal:** desarrollo enmarcado en el cronograma académico, con entregas parciales el 30/08 y el 27/09.
- **Datos de prueba:** se validará con datos de prueba y, de ser posible, con el caso real del centro de referencia. No se garantiza migración de datos históricos del sistema actual (fuente no confiable por sus fallas conocidas).

### MVP

Para la primera entrega se definió un MVP acotado al módulo de Agenda / Turnos, priorizando las funcionalidades indispensables para cumplir el objetivo core del sistema. Las funcionalidades incluidas en el MVP son:

- Ver disponibilidad y reservar un turno sin seña (paciente, actor externo sin cuenta, identificado por DNI y con datos personales básicos). La reserva **no exige** ficha médica ni consentimiento
- Vista básica del panel de Administrador (Agenda, Pacientes)
- Calendario visual de turnos para el admin/profesional (ver turnos del día/semana)
- Reserva manual por parte del admin/profesional
- Bloqueo de horarios por parte del profesional y del admin (descansos, no disponibilidad), que se descuenta de la disponibilidad ofrecida
- Soporte necesario para lo anterior: autenticación, ABM de servicios, reglas de agenda y disponibilidad horaria por profesional

### Fuera del MVP (planificado para etapas posteriores)

Los siguientes módulos forman parte del alcance proyectado del sistema y ya están diseñados (requerimientos y modelo de datos), pero **se implementan en etapas posteriores**:

| Módulo | Qué incluye | Prioridad |
|---|---|---|
| **Ficha médica** | Ficha dinámica configurable, versionada, con historial y renovación | Media |
| **Consentimientos** | Consentimientos versionados y registro de la versión firmada por cada paciente | Media |
| **Cobros** | Registro de señas y pagos, estado de cuenta por paciente. Incluye la integración con Mercado Pago para la validación automática de la seña, que no es indispensable para la primera versión funcional de la agenda | Media |
| **Notificaciones** | Emails de confirmación, recordatorio y cancelación/reagenda. Hasta entonces el link con token se muestra en pantalla al confirmar | Baja |
| **Reportes** | Estadísticas de turnos, ocupación y ventas | Baja |

Cuando la ficha médica y los consentimientos se implementen, el flujo de reserva sumará la verificación de ficha vigente y consentimiento vigente antes de confirmar. Hasta entonces, la reserva no los exige.

---

## 🏗️ 7. Stack Tecnológico

| Capa | Tecnología | Justificación |
|---|---|---|
| Backend | Spring Boot (Java) | Framework robusto y tipado, ideal para reglas de negocio complejas |
| Base de datos | PostgreSQL | Relacional, con integridad referencial, transacciones y restricciones (UNIQUE, CHECK, índices parciales) que sostienen reglas como "una sola ficha médica vigente por paciente" y el cálculo de disponibilidad de agenda |
| ORM | Spring Data JPA / Hibernate | Estándar de facto junto a Spring Boot |
| Frontend | React + TypeScript | SPA con estado complejo (wizard de reserva, calendario), tipado seguro |
| Autenticación | Spring Security + JWT | Manejo de roles, stateless, apto para SPA |
| Notificaciones | Email vía SendGrid (o SMTP similar) | Simple y de bajo costo para el alcance del proyecto |
| Documentación de API | Swagger / OpenAPI | Estándar ya usado en trabajos previos del equipo |
| Control de versiones | Git + GitHub | Trabajo colaborativo en equipo |

> **Decisión de diseño: ficha médica relacional (EAV), no JSONB.** La ficha se modela con tablas relacionales (`ficha_medica`, `ficha_medica_campo`, `ficha_medica_opcion`, `ficha_medica_respuesta`) y no como un documento JSONB. Los campos son filas, así que el admin puede agregar o desactivar campos sin migraciones ni cambios de código. Elegimos este enfoque porque necesitamos integridad referencial entre respuestas, campos y opciones, versionado de instancias, trazabilidad por respuesta (quién y cuándo) y poder consultar o reportar sobre respuestas individuales. **Costo asumido:** las consultas son más verbosas que con JSONB y el tipo del valor se valida en el backend según `tipo_dato`. PostgreSQL se elige por su solidez relacional y de restricciones, no por JSONB.

---

## 🗄️ 8. Modelo de Datos

El esquema de base de datos está compuesto por 14 tablas relacionales en PostgreSQL, con las decisiones de diseño justificadas (patrón EAV para la ficha médica dinámica, ficha médica versionada con una sola instancia vigente por paciente, versionado de consentimientos, disponibilidad horaria configurable por profesional y bloqueos de horario, entre otras).

- `usuario` contiene solo Administrador y Profesional; `paciente` es una tabla aparte, sin credenciales.
- `ficha_medica` es la instancia (versión) de la ficha de cada paciente; las respuestas cuelgan de ella y no directamente del paciente.
- `bloqueo_horario` representa las excepciones puntuales sobre la disponibilidad semanal del profesional.

- Detalle completo de tablas, tipos de datos e índices: [`database/tablas.md`](database/tablas.md)
- Diagrama entidad-relación: [`database/erd.md`](database/erd.md)

---

## 📁 Estructura del repositorio

```
Trabajo-Final/
├── README.md              → este archivo
├── docs/                  → documentación de gestión y diseño del proyecto
│   ├── 01-propuesta.md
│   ├── 02-requerimientos.md
│   ├── 03-modulos.md
│   └── 04-arquitectura.md
├── database/               → esquema de base de datos
│   ├── tablas.md
│   └── erd.md
├── backend/                → API REST en Spring Boot (Java/Gradle)
└── frontend/                → SPA en React + TypeScript
```

## 🚧 Estado actual

Proyecto en etapa de **2.ª Entrega — Diseño y Módulos**: esquema de base de datos (ficha médica versionada y bloqueos de horario), listado definitivo de módulos con prioridad y etapa, documento de arquitectura, y estructura base del backend (Spring Boot + Gradle) ya subidos al repositorio. Frontend en desarrollo. Siguiente paso: 3.ª Entrega, empezando por el MVP (Agenda / Turnos).

## 👨‍💻 Equipo

Proyecto desarrollado por un equipo de 3 estudiantes de la Tecnicatura Universitaria en Programación (UTN) como Trabajo Final Integrador.

- Abel Tomas Romero
- Nahuel Elvio Romero Alani
- Gastón Zarate
