# Arquitectura del proyecto: ElectroFit

## 1. Arquitectura elegida: en capas (Layered Architecture)

El backend se organiza en capas horizontales con responsabilidades separadas, según el patrón estándar de Spring Boot:

```text
  Cliente (React SPA)
          |
          v
+---------------------+
|     Controller      |  Recibe requests HTTP, valida la entrada y devuelve respuestas
+---------------------+
|      Service        |  Lógica de negocio: reglas de agenda, validación de ficha 
|                     |  médica, cálculo de estado de cuenta
+---------------------+
|     Repository      |  Acceso a datos (Spring Data JPA), sin lógica de negocio
+---------------------+
|     PostgreSQL      |  Persistencia
+---------------------+
```

### Justificación

- **Frente a microservicios:** el proyecto es single-tenant, de alcance acotado, con cronograma fijo y un equipo de 3 personas. Los microservicios agregan complejidad de infraestructura (orquestación, comunicación entre servicios, despliegue distribuido) que no se justifica a esta escala.
- **Frente a arquitectura hexagonal o Clean Architecture:** son adecuadas para reglas de negocio muy complejas o cuando hay que poder intercambiar la infraestructura. Aquí el motor de base de datos y el framework están definidos y no cambiarán durante el TFI, por lo que el costo extra de abstracción no aporta un beneficio real.
- **A favor de la arquitectura en capas:** es el patrón mejor documentado para Spring Boot, lo que reduce la curva de aprendizaje. Separa responsabilidades (el Controller no tiene lógica de negocio, el Repository no tiene validaciones), facilita testear cada capa por separado y mantiene el código ordenado a medida que crecen los 8 módulos.

## 2. Estructura de paquetes del backend

```text
backend/
  build.gradle              # dependencias y plugins
  settings.gradle
  gradlew / gradlew.bat
  src/
    main/
      java/com/electrofit/backend/
        config/             # Security, JWT, CORS, OpenAPI/Swagger
        security/           # servicio JWT, filtro de autenticación, user details
        controller/         # controladores REST, uno por módulo
        service/            # lógica de negocio por módulo
        repository/         # interfaces Spring Data JPA, una por entidad
        model/              # las 14 entidades JPA del modelo de datos
        dto/
          request/          # objetos de entrada
          response/         # objetos de salida
        enums/              # Rol, EstadoTurno, EstadoCobro, EstadoFicha, TipoDato, etc.
        exception/          # manejo global de excepciones (@ControllerAdvice)
        BackendApplication.java
      resources/
        application.properties
    test/java/com/electrofit/backend/
```

Decisiones de organización:

- **`config/` y `security/` separados:** `config/` agrupa la configuración transversal (CORS, Swagger, beans generales). `security/` concentra la autenticación y autorización (filtro JWT, generación y validación de tokens, carga de usuarios). Así ningún paquete mezcla responsabilidades.
- **`dto/request` y `dto/response` separados:** un mismo módulo suele necesitar formas distintas de entrada y salida para la misma entidad. Por ejemplo, `TurnoRequest` no incluye `id` ni `token_acceso`, que genera el backend, mientras que `TurnoResponse` sí.
- **`enums/` como paquete propio:** varios campos del modelo son `VARCHAR` con valores fijos (`usuario.rol`, `turno.estado`, `pago.tipo`, `pago.estado`, `ficha_medica_campo.tipo_dato`, `ficha_medica.estado`). Modelarlos como enums evita errores de tipeo y centraliza los valores válidos.

## 3. Frontend: SPA desacoplada

El frontend es una Single Page Application en React y TypeScript, desacoplada del backend y conectada solo por API REST (JSON). Esto permite:

- Desarrollar y probar frontend y backend en paralelo.
- Que el mismo backend sirva eventualmente a otros clientes, como una app móvil, sin modificarse.

## 4. Tecnologías definitivas

| Capa | Tecnología | Justificación |
| --- | --- | --- |
| Backend | Spring Boot (Java 21) | Framework robusto y tipado, con soporte maduro para las reglas de negocio del proyecto (validación de ficha médica, reglas de agenda configurables). |
| Build | Gradle (Groovy DSL) | Preferencia del equipo sobre Maven. Groovy por su curva de aprendizaje más simple y su mayor documentación en español frente a Kotlin DSL. |
| Base de datos | PostgreSQL | Relacional, con integridad referencial, transacciones y restricciones (UNIQUE, CHECK, índices parciales) que sostienen reglas como "una sola ficha médica vigente por paciente" y el cálculo de disponibilidad. La ficha médica se modela de forma relacional (EAV), no como JSONB. |
| ORM | Spring Data JPA / Hibernate | Estándar junto a Spring Boot; reduce el código repetitivo de acceso a datos. |
| Autenticación | Spring Security y JWT | Stateless, apto para una SPA que no comparte sesión con el servidor. |
| Frontend | React y TypeScript | Tipado seguro para un estado de UI complejo (wizard de reserva, calendario con validaciones de reglas). |
| Documentación de API | Swagger / OpenAPI (springdoc) | Documentación autogenerada y sincronizada con el código; estándar ya usado por el equipo. |
| Notificaciones | Spring Boot Starter Mail (SMTP) | Simple de configurar y de bajo costo, sin depender de un proveedor externo de pago. |
| Control de versiones | Git y GitHub | Trabajo colaborativo, historial de cambios y revisión de código vía Pull Requests. |

### Decisión de diseño: ficha médica relacional (EAV), no JSONB

La ficha se modela con tablas relacionales (`ficha_medica`, `ficha_medica_campo`, `ficha_medica_opcion`, `ficha_medica_respuesta`). Los campos son filas, por lo que el administrador agrega o desactiva campos sin migraciones ni cambios de código. Se eligió este enfoque por la integridad referencial entre respuestas, campos y opciones, el versionado de instancias, la trazabilidad por respuesta (quién y cuándo) y la posibilidad de consultar respuestas individuales.

**Costo asumido:** las consultas son más verbosas que con JSONB y el tipo del valor se valida en el backend según `tipo_dato`.

## 5. Comunicación frontend y backend

- **Protocolo:** HTTP/REST con JSON.
- **Autenticación:** JWT en el header `Authorization: Bearer <token>` en cada request autenticado.
- **CORS:** el backend acepta únicamente el origen del frontend desplegado.
