# Modelo de Datos — ElectroFit

El esquema está compuesto por **14 tablas** relacionales en PostgreSQL.

> **Usuarios vs. pacientes.** `usuario` contiene únicamente a quienes se autentican (Administrador y Profesional). `paciente` es una entidad de datos aparte, sin credenciales: el paciente es un **actor externo** que se identifica por DNI y gestiona su turno mediante `turno.token_acceso`.

## 1. usuario
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| nombre | VARCHAR(100) | |
| apellido | VARCHAR(100) | |
| email | VARCHAR(150) UNIQUE | login |
| password_hash | VARCHAR(255) | |
| rol | VARCHAR(20) | 'ADMIN' / 'PROFESIONAL' |
| activo | BOOLEAN | |
| creado_en | TIMESTAMP | |

## 2. paciente
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| dni | VARCHAR(20) UNIQUE | identificador clave |
| nombre | VARCHAR(100) | |
| apellido | VARCHAR(100) | |
| email | VARCHAR(150) | |
| telefono | VARCHAR(30) | |
| activo | BOOLEAN | |
| requiere_renovacion_ficha | BOOLEAN | marcado manual por el admin. Cuando el paciente completa una nueva ficha vuelve a `false` |
| creado_en | TIMESTAMP | |

> Entidad, no usuario: no tiene contraseña ni rol. No figura en la tabla `usuario`.

## 3. servicio
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| nombre | VARCHAR(100) | ej: "Sesión individual" |
| descripcion | TEXT | |
| duracion_minutos | INT | |
| precio | DECIMAL(10,2) | |
| activo | BOOLEAN | |

## 4. disponibilidad_profesional
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| profesional_id | BIGINT FK → usuario | |
| dia_semana | INT | 0=Domingo ... 6=Sábado |
| hora_inicio | TIME | |
| hora_fin | TIME | |
| activo | BOOLEAN | |

> Configurable por profesional desde el panel admin. Define las **franjas semanales recurrentes** en las que el profesional atiende. Las excepciones puntuales a esas franjas se representan con `bloqueo_horario`.

## 5. bloqueo_horario
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| profesional_id | BIGINT FK → usuario | profesional cuya agenda se bloquea |
| fecha_hora_inicio | TIMESTAMP | inicio del intervalo bloqueado |
| fecha_hora_fin | TIMESTAMP | fin del intervalo bloqueado. CHECK (fecha_hora_fin > fecha_hora_inicio) |
| motivo | VARCHAR(200) (nullable) | ej: "Descanso", "Capacitación", "Vacaciones" |
| creado_por | BIGINT FK → usuario | admin o profesional que lo cargó |
| creado_en | TIMESTAMP | |

> Un bloqueo es una **excepción puntual** sobre la disponibilidad semanal: el profesional deja de estar disponible en ese intervalo. Para bloquear a todo el centro (ej: un feriado) el admin crea un bloqueo por cada profesional. Ver "Disponibilidad efectiva" más abajo.

## 6. turno
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| paciente_id | BIGINT FK → paciente | |
| profesional_id | BIGINT FK → usuario | |
| servicio_id | BIGINT FK → servicio | |
| fecha_hora | TIMESTAMP | inicio del turno. El fin es `fecha_hora + servicio.duracion_minutos` |
| estado | VARCHAR(20) | 'PENDIENTE'/'CONFIRMADO'/'CANCELADO'/'COMPLETADO' |
| token_acceso | UUID UNIQUE | para el link del paciente |
| creado_en | TIMESTAMP | |

## 7. ficha_medica_campo
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| etiqueta | VARCHAR(150) | ej: "¿Tiene alguna lesión previa?" |
| tipo_dato | VARCHAR(20) | 'TEXTO'/'NUMERO'/'BOOLEANO'/'OPCION_MULTIPLE' |
| obligatorio | BOOLEAN | |
| orden | INT | orden de aparición en el form |
| activo | BOOLEAN | un campo **no se borra**: se desactiva, así las fichas históricas conservan sus respuestas |

## 8. ficha_medica_opcion
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| campo_id | BIGINT FK → ficha_medica_campo | |
| valor | VARCHAR(150) | ej: "Sí" / "No" / "A veces" |
| orden | INT | orden de aparición |

## 9. ficha_medica
Cada fila es una **instancia (versión) de la ficha médica** de un paciente. Un paciente puede tener varias a lo largo del tiempo, pero una sola vigente.

| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| paciente_id | BIGINT FK → paciente | |
| version | INT | 1, 2, 3... por paciente |
| estado | VARCHAR(20) | 'VIGENTE' / 'REEMPLAZADA' |
| completada_en | TIMESTAMP | |
| completada_por | BIGINT FK → usuario (nullable) | null si la completó el propio paciente |

> UNIQUE compuesto (paciente_id, version).
> Índice único parcial: `UNIQUE (paciente_id) WHERE estado = 'VIGENTE'` → garantiza una sola ficha vigente por paciente.

## 10. ficha_medica_respuesta
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| ficha_id | BIGINT FK → ficha_medica | **antes `paciente_id`**: la respuesta pertenece a una instancia de ficha, no directamente al paciente |
| campo_id | BIGINT FK → ficha_medica_campo | |
| valor | TEXT | el backend la interpreta según tipo_dato |
| completado_en | TIMESTAMP | |
| modificado_por | BIGINT FK → usuario (nullable) | null si la completó el paciente directamente |
| modificado_en | TIMESTAMP | última fecha de edición |

> UNIQUE compuesto (ficha_id, campo_id): una respuesta por campo **dentro de cada ficha**. Al renovar la ficha se crea una instancia nueva y las respuestas anteriores no se pisan.

## 11. consentimiento
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| titulo | VARCHAR(150) | |
| texto | TEXT | |
| version | INT | se incrementa cada vez que el admin lo edita |
| activo | BOOLEAN | |
| creado_en | TIMESTAMP | |

## 12. consentimiento_firma
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| paciente_id | BIGINT FK → paciente | |
| consentimiento_id | BIGINT FK → consentimiento | |
| version_firmada | INT | copia la versión al momento de firmar |
| firmado_en | TIMESTAMP | |

## 13. pago
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| turno_id | BIGINT FK → turno | |
| tipo | VARCHAR(20) | 'SEÑA' / 'PAGO_COMPLETO' / 'SALDO' |
| monto | DECIMAL(10,2) | |
| estado | VARCHAR(20) | 'PENDIENTE'/'CONFIRMADO' |
| metodo | VARCHAR(30) | 'TRANSFERENCIA'/'EFECTIVO'/etc |
| registrado_por | BIGINT FK → usuario | qué admin lo cargó |
| pagado_en | TIMESTAMP | |

## 14. regla_agenda
| Campo | Tipo | Notas |
|---|---|---|
| id | BIGSERIAL PK | |
| servicio_id | BIGINT FK → servicio (nullable) | si es null, aplica a todos |
| antelacion_minima_horas | INT | ej: 24 |
| permite_sobreagendamiento | BOOLEAN | |
| max_turnos_simultaneos | INT | si permite sobreagendar, cuántos |
| frecuencia_dias_por_dni | INT | ej: 7 (una vez por semana) |
| permite_cancelacion | BOOLEAN | |
| permite_reagenda | BOOLEAN | |
| plazo_cancelacion_horas | INT | ej: 12hs antes |

## Índices principales
- UNIQUE — `usuario.email`
- UNIQUE — `paciente.dni`
- UNIQUE — `turno.token_acceso`
- UNIQUE compuesto — `ficha_medica(paciente_id, version)`
- UNIQUE parcial — `ficha_medica(paciente_id) WHERE estado = 'VIGENTE'`
- UNIQUE compuesto — `ficha_medica_respuesta(ficha_id, campo_id)`
- INDEX — `turno.fecha_hora`
- INDEX — `turno.paciente_id`, `turno.profesional_id`
- INDEX — `bloqueo_horario(profesional_id, fecha_hora_inicio, fecha_hora_fin)`
- CHECK — `bloqueo_horario.fecha_hora_fin > bloqueo_horario.fecha_hora_inicio`

## Reglas de diseño

### Ficha médica: una instancia vigente + historial
- **Primera ficha:** al completarla se crea `ficha_medica` con `version = 1` y `estado = 'VIGENTE'`.
- **Renovación:** cuando el admin marca `paciente.requiere_renovacion_ficha = true`, la próxima vez que el paciente deba completar su ficha se crea una **nueva** `ficha_medica` (`version + 1`, `VIGENTE`). En la misma transacción la anterior pasa a `REEMPLAZADA` y el flag vuelve a `false`. Las respuestas viejas se conservan como historial.
- **Corrección vs. renovación:** si el profesional corrige un dato, se edita la respuesta de la ficha vigente (queda en `modificado_por` / `modificado_en`) y **no** se genera versión nueva. Solo la renovación genera versión.
- **Cambios en el formulario:** el admin agrega o desactiva campos (`ficha_medica_campo.activo`); nunca los borra. Una ficha nueva solo pide los campos activos; las fichas viejas conservan lo que respondieron.

### Disponibilidad efectiva de un profesional
Un horario se ofrece para reservar si, para el profesional y el servicio elegidos, se cumple **todo** lo siguiente:
1. Cae dentro de una franja activa de `disponibilidad_profesional` (según el día de la semana).
2. **No se superpone con ningún `bloqueo_horario`** del profesional. Hay superposición cuando `inicio_turno < bloqueo.fecha_hora_fin` y `bloqueo.fecha_hora_inicio < fin_turno` (con `fin_turno = fecha_hora + duracion_minutos`).
3. No supera la cantidad de turnos activos (`PENDIENTE` / `CONFIRMADO`) que permite `regla_agenda` (1 si no permite sobreagendamiento; `max_turnos_simultaneos` si lo permite).
4. Respeta `antelacion_minima_horas`.

Reglas del bloqueo:
- **Es una restricción dura:** el sobreagendamiento no lo anula, ni tampoco la reserva manual del admin/profesional.
- **Quién lo crea:** el admin para cualquier profesional; el profesional solo para sí mismo.
- **Si el intervalo contiene turnos activos**, el sistema no crea el bloqueo en silencio: informa los turnos en conflicto y exige reagendarlos o cancelarlos primero. Los turnos `CANCELADO` / `COMPLETADO` no cuentan.
- **Eliminar un bloqueo** libera automáticamente esos horarios, porque la disponibilidad se calcula en el momento de la consulta.
