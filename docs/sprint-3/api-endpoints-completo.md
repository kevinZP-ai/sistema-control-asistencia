# Documentación Completa de Endpoints REST — MVP (Sprint 2 + Sprint 3)

**Proyecto:** Sistema de Control de Asistencia (*AsistIA — Control Empresarial*)  
**Stack:** Java 21 · Spring Boot 3.4.3 · Spring Security JWT/RBAC · PostgreSQL 18 · Flyway (`V1`, `V2`, `V3`) · OpenPDF · Ollama Local · OpenAPI 3 (`/swagger-ui.html`)

> Los endpoints de Autenticación, Departamentos, Empleados, Turnos, Días Festivos, Tipos de Novedad y Auditoría permanecen documentados en detalle en [docs/sprint-2/api-endpoints.md](../sprint-2/api-endpoints.md). A continuación se documentan todos los endpoints operativos agregados en el **Sprint 3**.

---

## 1. Sistema y Salud

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `GET` | `/actuator/health` | Público | Sonda de salud para Docker/servidor (`{"status":"UP"}`). |
| `GET` | `/api/v1/sistema/hora-oficial` | Autenticado | Fecha y hora exacta oficial del servidor (`America/Bogota`) e indicador de festivo del día. |

---

## 2. Marcaciones y Asistencia Diaria (`RF-08`..`RF-13`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `POST` | `/api/v1/marcaciones` | Autenticado (empleado `ACTIVO`) | Registra `ENTRADA` o `SALIDA` usando estrictamente la hora oficial del servidor, 0 tolerancia y enfriamiento de 60s por mismo tipo. |
| `POST` | `/api/v1/marcaciones/ajustes` | `ADMIN_RRHH` | Agrega marcación correctiva inmutable (`motivoAjuste >= 10` caracteres) sin borrar registros originales y recalcula la jornada. |
| `GET` | `/api/v1/asistencia/mi-resumen` | Autenticado (con perfil empleado) | Devuelve turno vigente, estado del día, cooldowns, resumen del mes y últimas 5 jornadas. |
| `GET` | `/api/v1/asistencia/mi-historial` | Autenticado (con perfil empleado) | Historial paginado propio (`?desde=&hasta=&page=&size=`) con timestamps exactos. |
| `GET` | `/api/v1/asistencia/panel-diario` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Tablero diario y KPIs del día (`?fecha=&departamentoId=&estado=&q=`); `SUPERVISOR` acotado a sus departamentos. |
| `GET` | `/api/v1/asistencia/{id}/marcaciones` | Autenticado (acotado por rol) | Bitácora inmutable de marcaciones (originales y ajustes) de una jornada. |
| `POST` | `/api/v1/asistencia/cierre-diario` | `ADMIN_RRHH`, `ADMIN_SISTEMA` | Ejecuta el cierre diario (`?fecha=YYYY-MM-DD`, también programado automáticamente a las `23:59`): excluye festivos, marca `INCOMPLETO` si falta salida y `JUSTIFICADO`/`AUSENTE` si no hay entrada. |

---

## 3. Novedades y Soportes Documentales (`RF-15`..`RF-17`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `POST` | `/api/v1/novedades` | Autenticado (`multipart/form-data`) | Radica solicitud con `tipoNovedadId`, `fechaInicio`, `fechaFin`, `motivo`, `horaInicio?`, `horaFin?`, `empleadoId?` (solo RRHH) y `soporte?` (`PDF/JPG/PNG` ≤ 5 MB validado por magic bytes). Rechaza solapamientos `PENDIENTE`/`APROBADA` (`409`). |
| `GET` | `/api/v1/novedades` | Autenticado (acotado por rol) | Lista paginada (`?estado=&tipoNovedadId=&departamentoId=&q=`). |
| `GET` | `/api/v1/novedades/contadores` | Autenticado (acotado por rol) | Conteos por estado (`pendientes`, `aprobadas`, `rechazadas`, `canceladas`). |
| `GET` | `/api/v1/novedades/{id}` | Autenticado (acotado por rol) | Detalle de la solicitud. |
| `GET` | `/api/v1/novedades/{id}/soporte` | Autenticado (dueño, supervisor o RRHH/TI) | Descarga/previsualización segura del archivo adjunto (`403` a terceros). |
| `PATCH` | `/api/v1/novedades/{id}/aprobar` | `ADMIN_RRHH`, `SUPERVISOR` (no propia) | Aprueba y sincroniza automáticamente días laborables no festivos a `JUSTIFICADO` en `asistencia_diaria`. |
| `PATCH` | `/api/v1/novedades/{id}/rechazar` | `ADMIN_RRHH`, `SUPERVISOR` (no propia) | Rechaza exigiendo `comentarioResolucion` obligatorio (`400` si está vacío). |
| `PATCH` | `/api/v1/novedades/{id}/cancelar` | Solicitante dueño | Cancela únicamente mientras esté en estado `PENDIENTE`. |

---

## 4. Reportes, Exportaciones y Asistente IA (`RF-18`..`RF-22`)

| Método | Ruta | Roles permitidos | Descripción |
|---|---|---|---|
| `GET` | `/api/v1/reportes/analisis` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | KPIs verificados (`porcentajePuntualidad`, `tasaAusentismo`, `jornadasEsperadas`, `novedadesAprobadasPorTipo`), `porDepartamento`, `tendenciaSemanal` y `detalle` paginado (`tipoReporte`: `ASISTENCIA`, `RETARDOS`, `AUSENCIAS`, `NOVEDADES`; rango máximo 366 días). |
| `GET` | `/api/v1/reportes/exportar/csv` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Exportación CSV UTF-8 con BOM y neutralización de inyección de fórmulas (`=`, `+`, `-`, `@`). |
| `GET` | `/api/v1/reportes/exportar/pdf` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Exportación PDF corporativo generado con OpenPDF (KPIs + tabla de registros). |
| `POST` | `/api/v1/reportes/resumen-ia` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Asistente ejecutivo de solo lectura sobre agregados reales de PostgreSQL usando Ollama local (`llama3.2`) con degradación elegante determinística (`fallback-analitico-local`, HTTP `200`). |
| `GET` | `/api/v1/reportes/historial` | `ADMIN_RRHH`, `ADMIN_SISTEMA`, `SUPERVISOR` | Historial paginado de exportaciones y resúmenes IA registrados en `reportes_generados`. |
