# Sistema de Control de Asistencia (*AsistIA — Control Empresarial*)

Aplicativo web full-stack para el registro de **entrada y salida** (con fecha y hora exacta oficial del servidor, **sin tiempo de tolerancia**), detección automática de retardos y ausencias (excluyendo días festivos), gestión formal de novedades con soportes documentales y generación de reportes operativos y ejecutivos asistidos por IA local.

- **Backend:** Java 21 LTS · Spring Boot 3.4.3 · Spring Security (JWT + RBAC) · Spring Data JPA · Flyway (`V1`–`V3`) · PostgreSQL 18 · OpenPDF · Ollama Local · OpenAPI 3 (Swagger UI)
- **Frontend:** React 19 · TypeScript · Vite 6 · Tailwind CSS v4 · TanStack Query v5 · React Router v7 · Vitest + React Testing Library
- **Módulos funcionales:** Empleados · Marcaciones · Novedades · Reportes e IA · Auditoría
- **Ámbitos de apoyo de IA:** Diseño de base de datos y generación de reportes ejecutivos de solo lectura

---

## Estructura del Repositorio

```text
├── backend/                          # API REST Java 21 + Spring Boot 3.4.3 (Maven Wrapper)
│   ├── src/main/java/com/asistencia/ # Módulos: auth, sistema, departamento, empleado, turno, festivo, tiponovedad, asistencia, novedad, reporte, auditoria
│   ├── src/main/resources/
│   │   ├── application.yml           # Configuración base (lee variables desde backend/.env)
│   │   └── db/migration/             # Migraciones Flyway (V1 esquema 3FN, V2 catálogo/usuarios, V3 histórico demo)
│   ├── src/test/java/com/asistencia/ # 30 pruebas de integración contra PostgreSQL 18 real
│   └── .env.example                  # Plantilla de variables de entorno (copiar a backend/.env)
├── frontend/                         # SPA React + TypeScript + Vite + Tailwind CSS v4 (AsistIA)
│   ├── src/api/                      # Cliente fetch JWT + módulos REST tipados
│   ├── src/auth/                     # AuthContext, sesión y guardias RBAC por rol
│   ├── src/components/               # AppShell, KpiCard, StatusBadge, Modal, SlideOver, PaginationBar
│   ├── src/pages/                    # Login, Mi Marcación, Panel Diario, Organización, Novedades, Reportes IA, Auditoría
│   └── src/pages/__tests__/          # Pruebas de integración frontend con Vitest + React Testing Library
└── docs/
    ├── sprint-1/
    │   └── SRS-Sistema-Control-Asistencia.pdf
    ├── sprint-2/
    │   ├── control_asistencia.sql    # Script SQL consolidado (13 tablas 3FN + datos semilla)
    │   └── api-endpoints.md          # Documentación de endpoints Sprint 2 y cuentas semilla
    └── sprint-3/
        └── api-endpoints-completo.md # Documentación de endpoints operativos Sprint 3 (Marcaciones, Novedades, Reportes e IA)
```

---

## Documentación por Sprint

### Sprint 1 — Análisis y Diseño
- **Especificación de Requisitos de Software (SRS — PDF):** [docs/sprint-1/SRS-Sistema-Control-Asistencia.pdf](docs/sprint-1/SRS-Sistema-Control-Asistencia.pdf)

### Sprint 2 — Backend REST y Base de Datos PostgreSQL
- **Documentación de Endpoints Base y RBAC:** [docs/sprint-2/api-endpoints.md](docs/sprint-2/api-endpoints.md)
- **Script SQL consolidado (PostgreSQL 18 — 13 tablas en 3FN + semillas):** [docs/sprint-2/control_asistencia.sql](docs/sprint-2/control_asistencia.sql)
- **Migraciones automáticas Flyway:** [V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql), [V2__seed_data.sql](backend/src/main/resources/db/migration/V2__seed_data.sql) y [V3__seed_operational_demo.sql](backend/src/main/resources/db/migration/V3__seed_operational_demo.sql)

### Sprint 3 — Aplicación Integrada (Backend Operativo + Frontend SPA)
- **Documentación de Endpoints Operativos (Marcaciones, Novedades, Reportes e IA):** [docs/sprint-3/api-endpoints-completo.md](docs/sprint-3/api-endpoints-completo.md)

---

## Ejecución Local (Aplicación Integrada)

### 1. Requisitos previos
- **Java 21 LTS** (`java -version`)
- **Node.js 20+** y **npm** (`node -v`)
- **PostgreSQL 18** ejecutándose en `localhost:5432` con la base de datos `control_asistencia` (y `control_asistencia_test` para pruebas), ambas con la extensión `btree_gist`.
- *(Opcional)* **Ollama local** con `llama3.2` para resúmenes generativos; si no está activo, el backend aplica automáticamente el motor analítico determinístico (`fallback-analitico-local`).

### 2. Configurar variables de entorno del backend
Copia `backend/.env.example` a `backend/.env` (archivo ignorado por Git) y define tus credenciales locales de PostgreSQL y `JWT_SECRET`.

### 3. Ejecutar pruebas y levantar el backend (puerto `8080`)
```powershell
cd backend

# Ejecutar la suite completa de integración (30 pruebas contra PostgreSQL 18)
.\mvnw.cmd -B test

# Arrancar la API (ejecuta migraciones Flyway V1, V2 y V3 automáticamente)
.\mvnw.cmd spring-boot:run
```

### 4. Ejecutar pruebas y levantar el frontend SPA (puerto `5173`)
```powershell
cd frontend
npm install

# Ejecutar pruebas de integración frontend (Vitest + RTL)
npm test

# Iniciar servidor de desarrollo (con proxy automático /api -> http://localhost:8080)
npm run dev
```

### 5. Accesos locales
- **Aplicación web (*AsistIA*):** `http://localhost:5173`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Healthcheck Actuator:** `http://localhost:8080/actuator/health`

Consulta las cuentas semilla de desarrollo (`Admin123*`) y las reglas RBAC en [docs/sprint-2/api-endpoints.md](docs/sprint-2/api-endpoints.md).
