# Modelo de datos: ElectroFit

El esquema está compuesto por **14 tablas** relacionales en PostgreSQL. El diagrama entidad-relación está en [`erd.md`](erd.md).

> **Usuarios y pacientes.** `usuario` contiene únicamente a quienes se autentican (Administrador y Profesional). `paciente` es una entidad de datos aparte, sin credenciales: es un actor externo que se identifica por DNI y gestiona su turno mediante `turno.token_acceso`.

**Convenciones.** La columna *Restricciones* indica claves primarias, claves foráneas y unicidad. Todos los campos son `NOT NULL`, salvo los marcados como `nullable`. Las restricciones `CHECK` y los índices están en la sección "Índices y restricciones principales".

## 1. usuario

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| nombre | VARCHAR(100) | | |
| apellido | VARCHAR(100) | | |
| email | VARCHAR(150) | UNIQUE | Se usa para el login |
| password_hash | VARCHAR(255) | | |
| rol | VARCHAR(20) | | `ADMIN` o `PROFESIONAL` |
| activo | BOOLEAN | | |
| creado_en | TIMESTAMP | | |

## 2. paciente

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| dni | VARCHAR(20) | UNIQUE | Identificador clave del paciente |
| nombre | VARCHAR(100) | | |
| apellido | VARCHAR(100) | | |
| email | VARCHAR(150) | | |
| telefono | VARCHAR(30) | | |
| activo | BOOLEAN | | |
| requiere_renovacion_ficha | BOOLEAN | | Lo marca manualmente el administrador. Vuelve a `false` cuando el paciente completa una nueva ficha |
| creado_en | TIMESTAMP | | |

Es una entidad, no un usuario: no tiene contraseña ni rol y no figura en la tabla `usuario`.

## 3. servicio

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| nombre | VARCHAR(100) | | Ej: "Sesión individual" |
| descripcion | TEXT | nullable | |
| duracion_minutos | INT | | |
| precio | DECIMAL(10,2) | | Precio vigente. Cada turno guarda el precio con el que se reservó |
| activo | BOOLEAN | | |

## 4. disponibilidad_profesional

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| profesional_id | BIGINT | FK a `usuario` | |
| dia_semana | INT | | 0 = domingo, 6 = sábado |
| hora_inicio | TIME | | |
| hora_fin | TIME | | |
| activo | BOOLEAN | | |

Se configura por profesional desde el panel de administración y define las **franjas semanales recurrentes** en las que el profesional atiende. Las excepciones puntuales a esas franjas se representan con `bloqueo_horario`.

## 5. bloqueo_horario

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| profesional_id | BIGINT | FK a `usuario` | Profesional cuya agenda se bloquea |
| fecha_hora_inicio | TIMESTAMP | | Inicio del intervalo bloqueado |
| fecha_hora_fin | TIMESTAMP | | Fin del intervalo bloqueado |
| motivo | VARCHAR(200) | nullable | Ej: "Descanso", "Capacitación", "Vacaciones" |
| creado_por | BIGINT | FK a `usuario` | Administrador o profesional que lo cargó |
| creado_en | TIMESTAMP | | |

Un bloqueo es una **excepción puntual** sobre la disponibilidad semanal: el profesional deja de estar disponible en ese intervalo. Para bloquear a todo el centro (por ejemplo, un feriado), el administrador crea un bloqueo por cada profesional. Ver "Disponibilidad efectiva" más abajo.

## 6. turno

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| paciente_id | BIGINT | FK a `paciente` | |
| profesional_id | BIGINT | FK a `usuario` | |
| servicio_id | BIGINT | FK a `servicio` | |
| fecha_hora | TIMESTAMP | | Inicio del turno. El fin es `fecha_hora + servicio.duracion_minutos` |
| precio | DECIMAL(10,2) | | Copia de `servicio.precio` al momento de la reserva. El estado de cuenta usa este valor |
| estado | VARCHAR(20) | | `PENDIENTE`, `CONFIRMADO`, `CANCELADO` o `COMPLETADO` |
| token_acceso | UUID | UNIQUE | Para el link que usa el paciente |
| creado_en | TIMESTAMP | | |

## 7. ficha_medica_campo

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| etiqueta | VARCHAR(150) | | Ej: "¿Tiene alguna lesión previa?" |
| tipo_dato | VARCHAR(20) | | `TEXTO`, `NUMERO`, `BOOLEANO` u `OPCION_MULTIPLE` (se elige una sola opción de la lista) |
| obligatorio | BOOLEAN | | |
| orden | INT | | Orden de aparición en el formulario |
| activo | BOOLEAN | | Un campo **no se borra**: se desactiva, así las fichas históricas conservan sus respuestas |

## 8. ficha_medica_opcion

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| campo_id | BIGINT | FK a `ficha_medica_campo` | |
| valor | VARCHAR(150) | | Ej: "Sí", "No", "A veces" |
| orden | INT | | Orden de aparición |

## 9. ficha_medica

Cada fila es una **instancia (versión) de la ficha médica** de un paciente. Un paciente puede tener varias a lo largo del tiempo, pero una sola vigente.

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| paciente_id | BIGINT | FK a `paciente` | |
| version | INT | | 1, 2, 3... por paciente |
| estado | VARCHAR(20) | | `VIGENTE` o `REEMPLAZADA` |
| completada_en | TIMESTAMP | | |
| completada_por | BIGINT | FK a `usuario`, nullable | Nulo si la completó el propio paciente |

## 10. ficha_medica_respuesta

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| ficha_id | BIGINT | FK a `ficha_medica` | La respuesta pertenece a una instancia de ficha, no directamente al paciente |
| campo_id | BIGINT | FK a `ficha_medica_campo` | |
| valor | TEXT | | El backend lo interpreta según `tipo_dato`. Para `OPCION_MULTIPLE` se guarda el texto de la opción elegida. Se guarda una fila por cada campo respondido |
| completado_en | TIMESTAMP | | |
| modificado_por | BIGINT | FK a `usuario`, nullable | Nulo si nadie la corrigió después de completarse |
| modificado_en | TIMESTAMP | nullable | Fecha de la última corrección. Nulo si nunca se corrigió |

## 11. consentimiento

Cada fila es **una versión** de un consentimiento. Editar el texto no modifica la fila existente: crea una nueva y desactiva la anterior, de modo que el texto de cada versión firmada siempre se puede recuperar.

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| titulo | VARCHAR(150) | | Identifica al consentimiento a lo largo de sus versiones. No se modifica |
| texto | TEXT | | Texto de esta versión |
| version | INT | | 1, 2, 3... por título. Se incrementa en cada edición |
| activo | BOOLEAN | | Solo la versión más reciente de cada título está activa |
| creado_en | TIMESTAMP | | |

## 12. consentimiento_firma

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| paciente_id | BIGINT | FK a `paciente` | |
| consentimiento_id | BIGINT | FK a `consentimiento` | Versión exacta que firmó el paciente |
| version_firmada | INT | | Copia de `consentimiento.version`, para consulta directa |
| firmado_en | TIMESTAMP | | |

## 13. pago

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| turno_id | BIGINT | FK a `turno` | |
| tipo | VARCHAR(20) | | `SENIA`, `PAGO_COMPLETO` o `SALDO` |
| monto | DECIMAL(10,2) | | |
| estado | VARCHAR(20) | | `PENDIENTE` o `CONFIRMADO` |
| metodo | VARCHAR(30) | | `TRANSFERENCIA`, `EFECTIVO`, `MERCADO_PAGO` u otros métodos |
| referencia_externa | VARCHAR(100) | UNIQUE, nullable | Identificador de la operación en Mercado Pago. Nulo en pagos manuales |
| registrado_por | BIGINT | FK a `usuario`, nullable | Administrador que lo cargó. Nulo si lo validó Mercado Pago |
| pagado_en | TIMESTAMP | nullable | Nulo mientras el pago está pendiente |

## 14. regla_agenda

| Campo | Tipo | Restricciones | Notas |
| --- | --- | --- | --- |
| id | BIGSERIAL | PK | |
| servicio_id | BIGINT | FK a `servicio`, UNIQUE, nullable | Si es nulo, es la regla global y aplica a los servicios sin regla propia |
| antelacion_minima_horas | INT | | Ej: 24 |
| permite_sobreagendamiento | BOOLEAN | | |
| max_turnos_simultaneos | INT | nullable | Si permite sobreagendar, cuántos turnos simultáneos. Nulo si no permite |
| frecuencia_dias_por_dni | INT | | Ej: 7 (una vez por semana) |
| permite_cancelacion | BOOLEAN | | |
| permite_reagenda | BOOLEAN | | |
| plazo_cancelacion_horas | INT | nullable | Ej: 12 horas antes del turno. Aplica a la cancelación y a la reagenda por token |

## Índices y restricciones principales

| Tipo | Definición | Garantiza o sirve para |
| --- | --- | --- |
| UNIQUE | `usuario(email)` | Un solo usuario por email |
| UNIQUE | `paciente(dni)` | Un solo paciente por DNI |
| UNIQUE | `turno(token_acceso)` | Acceso del paciente a un único turno por token |
| UNIQUE | `pago(referencia_externa)` | Evitar registrar dos veces la misma operación de Mercado Pago |
| UNIQUE | `regla_agenda(servicio_id)` | Una sola regla por servicio |
| UNIQUE parcial | `regla_agenda((servicio_id IS NULL)) WHERE servicio_id IS NULL` | Una sola regla global |
| UNIQUE compuesto | `ficha_medica(paciente_id, version)` | Numeración de versiones sin repetidos por paciente |
| UNIQUE parcial | `ficha_medica(paciente_id) WHERE estado = 'VIGENTE'` | Una sola ficha vigente por paciente |
| UNIQUE compuesto | `ficha_medica_respuesta(ficha_id, campo_id)` | Una respuesta por campo dentro de cada ficha |
| UNIQUE compuesto | `consentimiento(titulo, version)` | Numeración de versiones sin repetidos por consentimiento |
| UNIQUE parcial | `consentimiento(titulo) WHERE activo = true` | Una sola versión activa por consentimiento |
| UNIQUE compuesto | `consentimiento_firma(paciente_id, consentimiento_id)` | Una firma por paciente y versión |
| INDEX | `turno(fecha_hora)` | Agenda completa por fecha |
| INDEX | `turno(profesional_id, fecha_hora)` | Agenda de un profesional y cálculo de disponibilidad |
| INDEX | `turno(paciente_id)` | Historial de turnos del paciente |
| INDEX | `bloqueo_horario(profesional_id, fecha_hora_inicio, fecha_hora_fin)` | Detección de superposiciones con bloqueos |
| INDEX | `disponibilidad_profesional(profesional_id, dia_semana)` | Franjas de atención de un profesional por día |
| INDEX | `pago(turno_id)` | Pagos de un turno y estado de cuenta |
| CHECK | `bloqueo_horario(fecha_hora_fin > fecha_hora_inicio)` | Intervalos de bloqueo válidos |
| CHECK | `disponibilidad_profesional(hora_fin > hora_inicio)` | Franjas horarias válidas |
| CHECK | `disponibilidad_profesional(dia_semana BETWEEN 0 AND 6)` | Día de la semana válido |
| CHECK | `servicio(duracion_minutos > 0)` | Duración positiva |
| CHECK | `servicio(precio >= 0)` y `turno(precio >= 0)` | Precios no negativos |
| CHECK | `pago(monto > 0)` | Montos positivos |

## Reglas de diseño

El detalle funcional de la ficha médica y del bloqueo de horarios está en [`docs/02-requerimientos.md`](../docs/02-requerimientos.md). Esta sección recoge cómo se reflejan en el modelo.

### Ficha médica: una instancia vigente más historial

- **Primera ficha:** al completarla se crea una fila en `ficha_medica` con `version = 1` y `estado = 'VIGENTE'`.
- **Renovación:** cuando el administrador marca `paciente.requiere_renovacion_ficha = true`, la próxima vez que el paciente deba completar su ficha se crea una **nueva** `ficha_medica`. En la misma transacción, primero la anterior pasa a `REEMPLAZADA` y el indicador vuelve a `false`, y luego se inserta la nueva (version + 1, VIGENTE). Las respuestas anteriores se conservan como historial.
- **Corrección:** si el profesional corrige un dato, se edita la respuesta de la ficha vigente (queda registrado en `modificado_por` y `modificado_en`) y no se genera versión nueva. Solo la renovación genera una versión.
- **Cambios en el formulario:** el administrador agrega o desactiva campos (`ficha_medica_campo.activo`) y nunca los borra. Una ficha nueva solo pide los campos activos; las fichas anteriores conservan lo que respondieron.

### Consentimientos: una fila por versión

- **Edición:** al editar un consentimiento, en la misma transacción primero la fila actual pasa a `activo = false` y luego se crea una fila nueva (`version + 1`, `activo = true`). Ninguna fila se borra ni se reescribe su texto.
- **Firma:** `consentimiento_firma.consentimiento_id` apunta a la fila exacta que el paciente aceptó, por lo que el texto firmado siempre se puede recuperar.
- **Vigencia:** un paciente tiene el consentimiento vigente si firmó la versión activa de cada título.

### Precio y pagos

- **Precio del turno:** al crear el turno se copia `servicio.precio` a `turno.precio`. Un cambio posterior en el precio del servicio no altera los turnos ya reservados.
- **Estado de cuenta:** se calcula como `turno.precio` menos la suma de los `pago` con `estado = 'CONFIRMADO'` de ese turno.
- **Mercado Pago:** un pago validado automáticamente se registra con `metodo = 'MERCADO_PAGO'`, `registrado_por` nulo y `referencia_externa` con el identificador de la operación.

### Disponibilidad efectiva de un profesional

Un horario se ofrece para reservar si, para el profesional y el servicio elegidos, se cumple **todo** lo siguiente:

1. Cae dentro de una franja activa de `disponibilidad_profesional`, según el día de la semana.
2. No se superpone con ningún `bloqueo_horario` del profesional. Hay superposición cuando `inicio_turno < bloqueo.fecha_hora_fin` y `bloqueo.fecha_hora_inicio < fin_turno`, con `fin_turno = fecha_hora + duracion_minutos`.
3. No supera la cantidad de turnos activos (`PENDIENTE` o `CONFIRMADO`) que permite `regla_agenda`: 1 si no permite sobreagendamiento, o `max_turnos_simultaneos` si lo permite. Los turnos `CANCELADO` y `COMPLETADO` no cuentan.
4. Respeta `antelacion_minima_horas`.

La regla aplicable es la del servicio y, si el servicio no tiene regla propia, la regla global.

El bloqueo es una restricción dura: ni el sobreagendamiento ni la reserva manual lo saltean. Si el intervalo a bloquear contiene turnos activos, el sistema no crea el bloqueo en silencio: informa los turnos en conflicto y exige reagendarlos o cancelarlos primero. La disponibilidad se calcula en el momento de la consulta, por lo que eliminar un bloqueo libera esos horarios automáticamente.
