# ElectroFit

Sistema de gestión de turnos, pacientes y cobros para centros de kinesiología.

Trabajo Final Integrador de la Tecnicatura Universitaria en Programación (UTN), modalidad a distancia.

## Problema

Un turno en un centro de kinesiología involucra tres dimensiones a la vez: operativa (disponibilidad de agenda), clínica (admisión del paciente) y contable (seña, pago o saldo pendiente). Las herramientas habituales (planillas, WhatsApp, sistemas genéricos) no las resuelven en conjunto. ElectroFit las integra en un único flujo, con reglas que el propio centro configura. El paciente reserva sin crear una cuenta, identificándose solo por DNI.

Detalle en [`docs/01-propuesta.md`](docs/01-propuesta.md).

## Roles

| Actor | Tipo | Alcance |
| --- | --- | --- |
| Administrador | Rol autenticado | Acceso total al sistema |
| Profesional | Rol autenticado | Su propia agenda y sus pacientes. Sin acceso a lo contable |
| Paciente | Actor externo, sin cuenta | Reserva por DNI y gestiona su turno con un link con token |

## Módulos

| # | Módulo | Etapa |
| --- | --- | --- |
| 1 | Autenticación | MVP |
| 2 | Servicios | MVP |
| 3 | Administración / Configuración | MVP (reglas y disponibilidad) y Posterior (ficha, consentimientos, landing) |
| 4 | Pacientes | MVP (alta por DNI) y Posterior (ficha y consentimientos) |
| 5 | Agenda / Turnos | MVP |
| 6 | Cobros / Cuentas | Posterior |
| 7 | Notificaciones | Posterior |
| 8 | Reportes | Posterior |

Todos los módulos forman parte del alcance. El MVP se acota a Agenda / Turnos y su soporte mínimo. Descripción, prioridades y dependencias en [`docs/03-modulos.md`](docs/03-modulos.md).

## MVP y etapas posteriores

El MVP se acota al módulo de Agenda / Turnos:

- Ver disponibilidad y reservar un turno sin seña (paciente sin cuenta, identificado por DNI). La reserva no exige ficha médica ni consentimiento.
- Vista básica del panel de Administrador (Agenda y Pacientes).
- Calendario visual de turnos para el administrador y el profesional (día y semana).
- Reserva manual por parte del administrador y el profesional.
- Bloqueo de horarios (descansos y no disponibilidad), que se descuenta de la disponibilidad ofrecida.
- Soporte necesario: autenticación, ABM de servicios, reglas de agenda y disponibilidad horaria por profesional.

Se implementan en etapas posteriores, pero forman parte del alcance y ya están diseñados: ficha médica, consentimientos, cobros (con Mercado Pago), notificaciones y reportes. Cuando ficha médica y consentimientos estén implementados, la reserva sumará la verificación de ambos antes de confirmar.

## Requerimientos y alcance

Requerimientos funcionales y no funcionales, definiciones de ficha médica versionada y bloqueo de horarios, inclusiones, exclusiones y límites del proyecto en [`docs/02-requerimientos.md`](docs/02-requerimientos.md).

## Arquitectura y tecnologías

Arquitectura en capas, backend y frontend desacoplados (API REST y SPA).

| Capa | Tecnología |
| --- | --- |
| Backend | Spring Boot (Java 21), Gradle |
| Base de datos | PostgreSQL, Spring Data JPA / Hibernate |
| Autenticación | Spring Security y JWT |
| Frontend | React y TypeScript |
| Documentación de API | Swagger / OpenAPI |
| Notificaciones | Spring Boot Starter Mail (SMTP) |

Justificación de cada decisión en [`docs/04-arquitectura.md`](docs/04-arquitectura.md).

## Modelo de datos

14 tablas relacionales en PostgreSQL. Decisiones principales: ficha médica dinámica con patrón EAV y versionada (una sola ficha vigente por paciente), consentimientos versionados, disponibilidad semanal por profesional y bloqueos de horario como excepciones puntuales. `usuario` contiene solo Administrador y Profesional; `paciente` es una tabla aparte, sin credenciales.

- Tablas, tipos de datos e índices: [`database/tablas.md`](database/tablas.md)
- Diagrama entidad-relación: [`database/erd.md`](database/erd.md)

## Estructura del repositorio

```text
Trabajo-Final/
  README.md
  docs/                    # Documentación de gestión y diseño del proyecto
    01-propuesta.md
    02-requerimientos.md
    03-modulos.md
    04-arquitectura.md
  database/                # Esquema de base de datos
    tablas.md
    erd.md
  backend/                 # API REST en Spring Boot (Java, Gradle)
  frontend/                # SPA en React y TypeScript
```

## Estado actual

2.ª entrega (diseño y módulos): esquema de base de datos, listado de módulos con prioridad y etapa, documento de arquitectura y estructura inicial del repositorio. Próximo paso: 3.ª entrega, comenzando por el MVP (Agenda / Turnos).

## Equipo

Equipo de 3 estudiantes de la Tecnicatura Universitaria en Programación (UTN):

- Abel Tomas Romero
- Nahuel Elvio Romero Alani
- Gastón Zarate
