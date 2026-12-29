# Guía de Sustentación y Dominio Técnico — *AsistIA (Control Empresarial)*

**Proyecto:** Sistema de Control de Asistencia  
**Criterio de rúbrica cubierto:** Sustentación y dominio técnico (10 / 100 puntos)  
**Repositorio:** `https://github.com/kevinZP-ai/sistema-control-asistencia`

---

## 1. Arquitectura Final del MVP

```mermaid
flowchart TB
    subgraph Cliente["Capa de Presentación (SPA — React 19 + TypeScript + Tailwind CSS v4)"]
        UI["6 Vistas Operativas + Mi Historial + Auditoría JSONB\n(Login · Mi Marcación · Mi Historial · Panel Diario · Organización · Novedades · Reportes IA · Auditoría)"]
        TQ["TanStack Query + AuthContext (JWT + RBAC) + Reloj Oficial"]
        UI --> TQ
    end

    subgraph Edge["Capa de Entrada (Contenedor Nginx 1.27 Alpine)"]
        NX["Nginx :8085\nSPA try_files · Proxy /api, /swagger-ui, /actuator/health"]
    end

    subgraph Backend["Capa de Negocio y Seguridad (Spring Boot 3.4.3 · Java 21 LTS)"]
        SEC["Spring Security Stateless JWT + RBAC (4 roles) + Bloqueo 5 intentos"]
        MOD["Módulos REST\nauth · sistema · departamento · empleado · turno · festivo · tiponovedad\nasistencia (0 tolerancia + Scheduler 23:59) · novedad (magic bytes) · reporte · auditoria"]
        SEC --> MOD
    end

    subgraph Datos["Capa de Persistencia y Servicios Locales"]
        PG[("PostgreSQL 18\n13 tablas 3FN · Flyway V1–V3 · btree_gist · JSONB")]
        FS[("Volumen uploads_data\nSoportes PDF/JPG/PNG ≤ 5 MB")]
        IA["Ollama Local (llama3.2)\nSolo lectura + fallback determinístico"]
    end

    TQ -->|"HTTPS / HTTP"| NX
    NX --> SEC
    MOD --> PG
    MOD --> FS
    MOD -.-> IA
```

---

## 2. Mapa de Cumplimiento de la Rúbrica (100 / 100 Puntos)

| Criterio de evaluación | Puntos | Evidencia exacta en el repositorio |
|---|---:|---|
| **1. Análisis de requisitos e historias de usuario** | **10** | [SRS-Sistema-Control-Asistencia.pdf](../sprint-1/SRS-Sistema-Control-Asistencia.pdf) (problema, usuarios, `RF-01`..`RF-22`, `RNF-01`..`RNF-10`, historias de usuario, backlog y prototipos *AsistIA*). |
| **2. Diseño de arquitectura y base de datos** | **15** | Esquema 3FN de 13 tablas con `btree_gist` y auditoría JSONB en [V1__init_schema.sql](../../backend/src/main/resources/db/migration/V1__init_schema.sql), [control_asistencia.sql](../sprint-2/control_asistencia.sql) y diagramas del SRS. |
| **3. Desarrollo del backend** | **15** | API REST Java 21 / Spring Boot 3.4.3 en `backend/src/main/java/com/asistencia/` (11 módulos), JWT + RBAC + bloqueo `423`, OpenAPI 3 (`/swagger-ui.html`), [api-endpoints.md](../sprint-2/api-endpoints.md) y [api-endpoints-completo.md](../sprint-3/api-endpoints-completo.md). |
| **4. Desarrollo del frontend** | **15** | SPA React 19 + TypeScript + Vite 6 + Tailwind v4 en `frontend/src/` fiel a los 6 mockups + `AuditoriaPage`, validaciones cliente + servidor y soporte responsive desktop/móvil. |
| **5. Integración y funcionamiento** | **15** | Integración real extremo a extremo (reloj oficial, marcaciones, novedades con PDF, sincronización `JUSTIFICADO`, reportes CSV/PDF e IA) + despliegue completo en contenedores ([docker-compose.yml](../../docker-compose.yml), [render.yaml](../../render.yaml), [guia-despliegue.md](guia-despliegue.md)). |
| **6. Pruebas de software y calidad** | **15** | `30/30` pruebas backend contra PostgreSQL 18 + `12/12` pruebas frontend Vitest/RTL + `7/7` pruebas E2E Playwright contra Docker + [pruebas-funcionales-y-usabilidad.md](pruebas-funcionales-y-usabilidad.md). |
| **7. Uso responsable y documentado de IA** | **5** | [uso-responsable-ia.md](uso-responsable-ia.md) (diseño BD 3FN + reportes ejecutivos solo lectura con Ollama local, privacidad sin PII externa y degradación elegante `fallback-analitico-local`). |
| **8. Sustentación y dominio técnico** | **10** | Esta guía (`docs/sprint-4/guia-sustentacion.md`), flujo Git profesional con ramas `feat/*` y Pull Requests `#1`–`#6` sobre `main` protegido. |
| **Total** | **100** | **Cobertura completa del MVP y de todos los entregables de las 4 semanas.** |

---

## 3. Guion de Demostración en Vivo (10 Minutos)

### Preparación previa (1 minuto antes de presentar)
```bash
docker compose --env-file .env.docker.example up -d --wait
```
Abrir `http://localhost:8085` en el navegador (y `http://localhost:8085/swagger-ui/index.html` en una segunda pestaña).

### Cuentas demo pre-cargadas (contraseña común de desarrollo: `Admin123*`)
| Rol | Correo | Pantalla de inicio |
|---|---|---|
| `EMPLEADO` | `empleado@empresa.com` | `/mi-marcacion` |
| `SUPERVISOR` | `supervisor@empresa.com` | `/panel-diario` (acotado a Tecnología) |
| `ADMIN_RRHH` | `rrhh@empresa.com` | `/panel-diario` (acceso operativo global) |
| `ADMIN_SISTEMA` | `admin.ti@empresa.com` | `/auditoria` (bitácora JSONB exclusiva) |

### Recorrido paso a paso (10 minutos)
1. **Minutos 0–1 (Login y Seguridad):** Mostrar la pantalla de acceso, intentar una clave errónea (destacar el bloqueo automático por 15 min tras 5 fallos) e iniciar sesión como **Empleado** (`empleado@empresa.com`).
2. **Minutos 1–3 (Portal Empleado — Marcación con Cero Tolerancia):**
   - Señalar el reloj sincronizado con la **hora oficial del servidor** (`America/Bogota`) y el turno vigente (`08:00 – 17:00`, 0 tolerancia).
   - Clic en **Registrar Entrada** (mostrar el timestamp exacto `DD/MM/YYYY HH:mm:ss` y el cambio automático a **Registrar Salida**; explicar el enfriamiento anti-duplicado de 60 segundos).
   - Abrir **Mi Historial** y mostrar la trazabilidad de jornadas previas (`V3`).
   - Intentar ir manualmente a `/auditoria` -> demostrar redirección automática por **RBAC**.
3. **Minutos 3–4.5 (Supervisor — Alcance Acotado y Segregación):**
   - Cerrar sesión e ingresar como **Supervisor** (`supervisor@empresa.com`).
   - Mostrar en **Panel Diario** que solo visualiza al personal de **Tecnología** (no RR.HH.).
   - Abrir **Novedades**, seleccionar su propia solicitud pendiente (`Carlos Ramírez`) y mostrar el bloqueo de **segregación de funciones** que impide auto-aprobación.
4. **Minutos 4.5–7.5 (Admin RR.HH. — Operación Completa):**
   - Ingresar como **Admin RR.HH.** (`rrhh@empresa.com`).
   - **Panel Diario:** mostrar los 5 KPIs, abrir la bitácora de marcaciones de una fila (SlideOver) y mostrar el modal **Registrar ajuste auditado** (explicando que nunca borra la marcación original).
   - **Organización:** recorrer las 4 pestañas (*Empleados*, *Departamentos*, *Plantillas de Turnos* sin campo tolerancia y *Días Festivos* excluidos del cierre diario) + SlideOver de historial de turnos.
   - **Novedades:** abrir **Nueva Solicitud**, adjuntar un PDF válido (mencionando validación de *magic bytes* ≤ 5 MB) y **Aprobar** una novedad mostrando el aviso de sincronización automática a `JUSTIFICADO`.
5. **Minutos 7.5–9 (Reportes, Exportación y Asistente IA):**
   - Abrir **Reportes e IA**, mostrar los 4 KPIs y las 2 gráficas (*Puntualidad vs Retardos por Departamento* y *Tendencia semanal de ausentismo*).
   - Hacer clic en un chip del **Asistente de Reportes IA** -> mostrar el Resumen Ejecutivo, el badge *"Solo lectura · Datos reales verificados"* y el modelo (`llama3.2` o `fallback-analitico-local`).
   - Descargar **CSV** y **PDF** y abrir **Historial de reportes** para mostrar el registro en `reportes_generados`.
6. **Minutos 9–10 (Admin TI — Auditoría JSONB y Arquitectura Docker):**
   - Ingresar como **Admin TI** (`admin.ti@empresa.com`), filtrar la bitácora en **Auditoría del Sistema** y abrir **Ver JSON** mostrando el diff `datos_anteriores` / `datos_nuevos`.
   - Cerrar mostrando brevemente Swagger UI y `docker compose ps` con los 3 contenedores `healthy`.

---

## 4. Banco de Preguntas Técnicas de Sustentación

1. **¿Cómo garantizan que un empleado no manipule la hora de su computador para evitar retardos?**  
   El frontend nunca envía la hora de marcación. `POST /api/v1/marcaciones` solo recibe `{ tipo, origen }` y calcula el timestamp en el servidor mediante un bean `Clock` configurado en `America/Bogota` (`TimeConfig.java`), evaluando puntualidad con **cero tolerancia** (`08:00:01` frente a `08:00:00` ya registra `RETARDO` ≥ 1 min).

2. **¿Cómo evitan falsas ausencias en días festivos o fines de semana?**  
   El proceso de cierre diario (`AsistenciaScheduler` a las `23:59` y `POST /api/v1/asistencia/cierre-diario`) y el cálculo de `jornadasEsperadas` en `ReporteService` consultan `dias_festivos` activos y la tabla normalizada `turno_dias` (`dia_semana` `1..7`, mapeada como `@ElementCollection diasLaborables` en JPA) del turno vigente del empleado. Si un día es festivo o no laborable, no se genera `AUSENTE`, aunque el empleado sí puede marcar si asiste de forma extraordinaria.

3. **¿Por qué usan `btree_gist` en PostgreSQL 18?**  
   Para impedir desde la propia base de datos que un empleado tenga dos turnos con vigencias solapadas en `empleado_turnos` (`EXCLUDE USING gist (empleado_id WITH =, daterange(fecha_inicio, fecha_fin, '[]') WITH &&)`, donde PostgreSQL interpreta `fecha_fin IS NULL` como límite superior abierto). Al asignar un turno nuevo, el servicio cierra el anterior el día previo de forma atómica preservando el historial.

4. **¿Qué pasa si RR.HH. corrige una marcación errónea? ¿Se pierde evidencia?**  
   No. `marcaciones` es inmutable (*append-only*). `POST /api/v1/marcaciones/ajustes` inserta una nueva fila con `es_ajuste = true`, `motivo_ajuste` obligatorio (≥ 10 caracteres) y `registrado_por`, recalcula `asistencia_diaria` tomando el último registro por orden de bitácora (`ORDER BY id DESC`) y escribe el antes/después en `auditoria_eventos`.

5. **¿Cómo protegen la carga y descarga de archivos de novedades (incapacidades)?**  
   `SoporteStorageService` valida tamaño máximo (5 MB), extensión permitida y **magic bytes reales** (`%PDF`, `FF D8 FF` JPG, `89 50 4E 47` PNG) para rechazar archivos renombrados; guarda el archivo con nombre `<UUID>.<ext>` en un volumen fuera del webroot con protección contra *path traversal*; y `GET /api/v1/novedades/{id}/soporte` exige JWT y valida pertenencia/supervisión/RR.HH. (`403` a terceros).

6. **¿Cómo está implementada la seguridad JWT y RBAC?**  
   Spring Security en modo `STATELESS` con filtro `JwtAuthenticationFilter` (HMAC-SHA256 ≥ 256 bits) y anotaciones `@PreAuthorize` por endpoint más validación de alcance por departamento en capa de servicio para `SUPERVISOR`. Las contraseñas se cifran con BCrypt, 5 intentos fallidos bloquean la cuenta 15 minutos (`423 Locked`), y RR.HH. no puede crear cuentas `ADMIN_SISTEMA` (anti-escalamiento de privilegios).

7. **¿Por qué el borrado de empleados y catálogos es lógico y no físico?**  
   Para preservar la integridad referencial e histórica de asistencias, marcaciones y reportes pasados. Al inactivar un empleado se registra `fecha_retiro` y se desactiva su usuario (`activo = false`), pero `ReporteService` sigue incluyendo sus jornadas esperadas hasta `fecha_retiro` en consultas históricas.

8. **¿Cómo previenen alucinaciones y fugas de privacidad en el módulo de IA?**  
   La IA es de **solo lectura**, se ejecuta localmente vía **Ollama** (sin enviar PII ni documentos a la nube) y recibe únicamente KPIs previamente calculados en PostgreSQL. Si Ollama no responde, `ReporteService` aplica degradación elegante determinística (`fallback-analitico-local`, HTTP `200`) etiquetada en pantalla y auditada en `reportes_generados`.

9. **¿Qué vulnerabilidades evitaron en la exportación CSV y en el frontend?**  
   En `ReporteService.csvCell` se incluye BOM UTF-8 (compatibilidad Excel) y se neutraliza **CSV Formula Injection** prefijando con `'` celdas que inicien por `=`, `+`, `-`, `@`, `\t`, `\r` o `\n`. En el frontend se evita `dangerouslySetInnerHTML`, se sincroniza el token síncronamente en `AuthContext` para evitar `401` tras `F5` y se limpia la caché de TanStack Query al cambiar de sesión.

10. **¿Por qué eligieron `ddl-auto: validate` con Flyway en lugar de `update`?**  
    Porque en producción el esquema debe evolucionar mediante migraciones SQL versionadas, revisables y reproducibles (`V1`, `V2`, `V3`). `validate` hace que Hibernate verifique al arrancar que las entidades JPA coincidan exactamente con las tablas migradas por Flyway.

11. **¿Cómo funciona el despliegue con Docker Compose y Nginx?**  
    Son builds multi-stage livianos: `backend` corre como usuario no-root `appuser` en JRE 21 Alpine y solo se expone en la red interna (`expose: 8080`); `postgres:18-alpine` persiste en `pg_data` (`/var/lib/postgresql`) y tampoco se expone al host; `frontend` (Nginx 1.27 Alpine) actúa como único punto de entrada (`:8085`) sirviendo la SPA y proxeando `/api/`, `/swagger-ui` y `/actuator/health`.

12. **¿Cómo se aseguró la calidad mediante pruebas automatizadas?**  
    Con tres niveles complementarios: 30 pruebas de integración backend contra PostgreSQL 18 real (incluyendo `@MockitoBean Clock` para simular tiempos exactos de retardo y cierre diario), 12 pruebas de componentes/auth en Vitest + RTL, y 7 flujos E2E reales en Chromium con Playwright sobre los contenedores Docker en vivo.
