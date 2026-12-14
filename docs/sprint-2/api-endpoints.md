# Documentación de Endpoints REST — Sprint 2

**Proyecto:** Sistema de Control de Asistencia  
**Stack:** Java 21 LTS · Spring Boot 3.4.3 · Spring Security (JWT + RBAC) · Spring Data JPA · PostgreSQL 18 · Flyway · OpenAPI 3 (Swagger UI)  
**URL base local:** `http://localhost:8080`

---

## 1. Ejecución local y Swagger UI

### Requisitos previos
- **Java 21 LTS** (`java -version`)
- **PostgreSQL 18** ejecutándose en `localhost:5432` con las bases de datos `control_asistencia` (desarrollo) y `control_asistencia_test` (pruebas), ambas con extensión `btree_gist` habilitada.
- Archivo local `backend/.env` creado a partir de `backend/.env.example` (ignorado por Git).

### Comandos principales (desde `backend/`)
```powershell
# Compilar y ejecutar toda la suite de pruebas de integración contra PostgreSQL 18
.\mvnw.cmd -B test

# Levantar el backend en http://localhost:8080 (ejecuta migraciones Flyway V1 y V2 automáticamente)
.\mvnw.cmd spring-boot:run
```

### Documentación interactiva OpenAPI 3
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Especificación OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

En Swagger UI, haz clic en **Authorize**, inicia sesión primero con `POST /api/v1/auth/login` y pega el valor del campo `accessToken` para probar cualquier endpoint protegido.

---

## 2. Esquema de Base de Datos (PostgreSQL 18 — 3FN)

Las migraciones Flyway en `backend/src/main/resources/db/migration/` construyen y siembran la base de datos física completa:

| Migración / Script | Contenido |
|---|---|
| `backend/src/main/resources/db/migration/V1__init_schema.sql` | 13 entidades en 3FN (`usuarios`, `departamentos`, `empleados`, `turnos`, `turno_dias`, `empleado_turnos`, `dias_festivos`, `tipos_novedad`, `novedades`, `asistencia_diaria`, `marcaciones`, `reportes_generados`, `auditoria_eventos`), extensión `btree_gist`, restricción anti-solapamiento `ex_empleado_turnos_no_solapamiento` y 7 índices de rendimiento. |
| `backend/src/main/resources/db/migration/V2__seed_data.sql` | 4 usuarios semilla (BCrypt), 3 departamentos, 3 empleados, 2 turnos diurnos sin tolerancia con `turno_dias`, asignaciones iniciales en `empleado_turnos`, 6 días festivos 2026 y 6 tipos de novedad. |
| `docs/sprint-2/control_asistencia.sql` | Script SQL consolidado (`V1 + V2` en transacción única) listo para ejecutar directamente desde pgAdmin, DBeaver o `psql`. |

### Reglas de dominio garantizadas por esquema y API
- **Cero tiempo de tolerancia:** La tabla `turnos` y sus DTOs **no** incluyen `tolerancia_minutos`. Solo turnos diurnos (`hora_salida > hora_entrada`).
- **Bitácora de marcaciones estricta:** `marcaciones.tipo` solo admite `ENTRADA` y `SALIDA`.
- **Historial de turnos sin solapamientos:** Asignar un turno nuevo cierra automáticamente la asignación vigente en `fecha_inicio - 1 día` y PostgreSQL refuerza no-solapamiento con `EXCLUDE USING gist (empleado_id WITH =, daterange(fecha_inicio, fecha_fin, '[]') WITH &&)`.
- **Borrado lógico:** Inactivar un empleado conserva todo su historial, fija `estado = INACTIVO` + `fecha_retiro` y desactiva inmediatamente su cuenta de usuario.

---

## 3. Cuentas semilla de desarrollo (`V2__seed_data.sql`)

Todas las cuentas de desarrollo usan la contraseña **`Admin123*`** (hash BCrypt):

| Correo | Rol | Alcance |
|---|---|---|
| `admin.ti@empresa.com` | `ADMIN_SISTEMA` | Auditoría global (`GET /api/v1/auditoria`) y consulta organizacional |
| `rrhh@empresa.com` | `ADMIN_RRHH` | CRUD completo de departamentos, empleados, turnos, asignaciones, días festivos y tipos de novedad |
| `supervisor@empresa.com` | `SUPERVISOR` | Consulta acotada únicamente a sus departamentos supervisados y su equipo (`TEC`) |
| `empleado@empresa.com` | `EMPLEADO` | Perfil propio (`/auth/me`), su historial de turnos y catálogos activos (turnos, festivos, tipos de novedad) |

---

## 4. Catálogo de Endpoints REST

### 4.1 Autenticación (`RF-01`, `RF-02`)

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/api/v1/auth/login` | Público | Autentica email + contraseña, devuelve JWT Bearer, registra `ultimo_acceso` y bloquea la cuenta 15 min tras 5 fallos consecutivos (`423 Locked`). |
| `GET` | `/api/v1/auth/me` | Autenticado | Devuelve el perfil y rol del usuario dueño del JWT vigente. |

**Ejemplo `POST /api/v1/auth/login`:**
```json
{
  "email": "rrhh@empresa.com",
  "password": "Admin123*"
}
```
**Respuesta `200 OK`:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 28800,
  "usuario": {
    "id": 2,
    "email": "rrhh@empresa.com",
    "rol": "ADMIN_RRHH",
    "activo": true,
    "ultimoAcceso": "2026-12-14T15:00:00-05:00"
  }
}
```

---

### 4.2 Departamentos (`RF-03`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/departamentos` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Lista departamentos (`SUPERVISOR` solo ve los que supervisa). |
| `GET` | `/api/v1/departamentos/{id}` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Consulta departamento por ID (`403` si el supervisor no lo lidera). |
| `POST` | `/api/v1/departamentos` | `ADMIN_RRHH` | Crea departamento validando código y nombre únicos (`409` en duplicado). |
| `PUT` | `/api/v1/departamentos/{id}` | `ADMIN_RRHH` | Actualiza datos del departamento. |
| `PATCH` | `/api/v1/departamentos/{id}/supervisor` | `ADMIN_RRHH` | Asigna o remueve supervisor (debe ser un empleado `ACTIVO`). |
| `PATCH` | `/api/v1/departamentos/{id}/inactivar` | `ADMIN_RRHH` | Inactiva el departamento (`409` si tiene empleados activos vinculados). |

**Ejemplo `POST /api/v1/departamentos`:**
```json
{
  "codigo": "FIN",
  "nombre": "Finanzas y Contabilidad",
  "descripcion": "Gestión financiera y contable",
  "supervisorId": null
}
```

---

### 4.3 Empleados (`RF-04`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/empleados` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Búsqueda paginada por `q`, `departamentoId`, `estado`, `page`, `size`, `sort`. `SUPERVISOR` queda acotado a sus departamentos. |
| `GET` | `/api/v1/empleados/{id}` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Consulta detalle del empleado (`403` fuera del alcance del supervisor). |
| `POST` | `/api/v1/empleados` | `ADMIN_RRHH` | Crea el empleado y su cuenta `usuarios` asociada (hash BCrypt). Valida unicidad de `codigoEmpleado`, `documentoIdentidad` y `email` (`409`). Rechaza con `403` la creación de cuentas `ADMIN_SISTEMA`. |
| `PUT` | `/api/v1/empleados/{id}` | `ADMIN_RRHH` | Actualiza datos laborales y departamento del empleado. |
| `PATCH` | `/api/v1/empleados/{id}/inactivar` | `ADMIN_RRHH` | Borrado lógico: registra `fechaRetiro`, cambia `estado` a `INACTIVO`, bloquea la cuenta de usuario asociada y registra auditoría (`409` si el empleado supervisa un departamento activo). |

**Ejemplo `PATCH /api/v1/empleados/{id}/inactivar`:**
```json
{
  "fechaRetiro": "2026-06-30"
}
```

---

### 4.4 Turnos y Asignación Histórica (`RF-05`, `RF-06`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/turnos` | Autenticado | Lista turnos (soporta `?soloActivos=true`). |
| `GET` | `/api/v1/turnos/{id}` | Autenticado | Consulta detalle de un turno y sus `diasLaborables` (`1..7`). |
| `POST` | `/api/v1/turnos` | `ADMIN_RRHH` | Crea turno diurno (`horaSalida > horaEntrada`, al menos un día `1..7`, sin tolerancia). |
| `PUT` | `/api/v1/turnos/{id}` | `ADMIN_RRHH` | Actualiza horario y días laborables del turno. |
| `PATCH` | `/api/v1/turnos/{id}/inactivar` | `ADMIN_RRHH` | Inactiva el turno preservando asignaciones históricas. |
| `GET` | `/api/v1/empleados/{empleadoId}/turnos` | Autenticado (acotado por rol) | Historial de asignaciones de turno ordenado descendentemente por `fechaInicio`. `EMPLEADO` solo consulta el propio; `SUPERVISOR` consulta el propio y el de su equipo. |
| `POST` | `/api/v1/empleados/{empleadoId}/turnos` | `ADMIN_RRHH` | Asigna turno al empleado cerrando automáticamente la vigencia abierta en `fechaInicio - 1 día` y rechazando cualquier solapamiento (`409`). |

**Ejemplo `POST /api/v1/turnos`:**
```json
{
  "nombre": "Turno Tarde Soporte",
  "horaEntrada": "09:00:00",
  "horaSalida": "18:00:00",
  "diasLaborables": [1, 2, 3, 4, 5]
}
```

**Ejemplo `POST /api/v1/empleados/{empleadoId}/turnos`** (`fechaFin` es opcional; si se omite queda vigente indefinidamente):
```json
{
  "turnoId": 2,
  "fechaInicio": "2026-04-01",
  "fechaFin": null
}
```

---

### 4.5 Días Festivos (`RF-07`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/dias-festivos` | Autenticado | Lista festivos ordenados por fecha (soporta `?anio=2026` y `?soloActivos=true`). |
| `GET` | `/api/v1/dias-festivos/{id}` | Autenticado | Consulta día festivo por ID. |
| `POST` | `/api/v1/dias-festivos` | `ADMIN_RRHH` | Registra día festivo (`409` si la fecha ya existe). |
| `PUT` | `/api/v1/dias-festivos/{id}` | `ADMIN_RRHH` | Actualiza fecha, nombre o descripción. |
| `PATCH` | `/api/v1/dias-festivos/{id}/inactivar` | `ADMIN_RRHH` | Inactiva el día festivo. |

---

### 4.6 Tipos de Novedad (`RF-14`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/tipos-novedad` | Autenticado | Lista el catálogo de tipos de novedad (soporta `?soloActivos=true`). |
| `GET` | `/api/v1/tipos-novedad/{id}` | Autenticado | Consulta un tipo de novedad por ID. |
| `POST` | `/api/v1/tipos-novedad` | `ADMIN_RRHH` | Crea tipo de novedad validando código y nombre únicos (`409`). |
| `PUT` | `/api/v1/tipos-novedad/{id}` | `ADMIN_RRHH` | Actualiza reglas del tipo de novedad (`justificaAusencia`, `esRemunerada`, `requiereSoporte`, `requiereAprobacion`). |
| `PATCH` | `/api/v1/tipos-novedad/{id}/inactivar` | `ADMIN_RRHH` | Inactiva el tipo de novedad para que no aparezca en `soloActivos=true`. |

---

### 4.7 Auditoría (`RNF-09`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/auditoria` | `ADMIN_SISTEMA` | Consulta paginada de eventos críticos almacenados en `auditoria_eventos` (`JSONB`). Soporta filtro `?entidad=EMPLEADOS`. Solo lectura. |

---

## 5. Formato Estándar de Errores (`ApiError`)

Todas las respuestas de error (`400`, `401`, `403`, `404`, `405`, `409`, `415`, `423`, `500`) devuelven JSON uniforme:

```json
{
  "timestamp": "2026-12-14T15:00:00-05:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Error de validación en los datos enviados.",
  "path": "/api/v1/turnos",
  "fieldErrors": {
    "nombre": "El nombre del turno es obligatorio"
  }
}
```

| Código HTTP | Significado en la API |
|---|---|
| `400 Bad Request` | Error de Bean Validation, JSON malformado o regla de fechas/horarios inválida (`horaSalida <= horaEntrada`, `fechaRetiro < fechaIngreso`). |
| `401 Unauthorized` | Credenciales incorrectas, cuenta inactiva, token ausente o JWT expirado/inválido. |
| `403 Forbidden` | Usuario autenticado sin permiso de rol o fuera del alcance de supervisión. |
| `404 Not Found` | Recurso o ruta inexistente. |
| `405 Method Not Allowed` | Método HTTP no soportado para la ruta solicitada. |
| `409 Conflict` | Duplicado único (código, documento, correo, fecha festiva), departamento con empleados activos, inactivación de supervisor activo o solapamiento de vigencias de turno. |
| `415 Unsupported Media Type` | Encabezado `Content-Type` no soportado (la API espera `application/json`). |
| `423 Locked` | Cuenta bloqueada temporalmente (15 minutos) tras 5 intentos fallidos consecutivos de login. |
