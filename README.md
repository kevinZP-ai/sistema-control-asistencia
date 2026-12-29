# Sistema de Control de Asistencia (*AsistIA — Control Empresarial*)

Aplicativo web full-stack (MVP completo) para el registro de **entrada y salida** con fecha y hora exacta oficial del servidor (**sin tiempo de tolerancia**), detección automática de retardos y ausencias (excluyendo días festivos), gestión formal de novedades con soportes documentales, auditoría inmutable JSONB y generación de reportes operativos y ejecutivos asistidos por IA local.

- **Backend:** Java 21 LTS · Spring Boot 3.4.3 · Spring Security (JWT + RBAC) · Spring Data JPA · Flyway (`V1`–`V3`) · PostgreSQL 18 · OpenPDF · Ollama Local · OpenAPI 3 (Swagger UI)
- **Frontend:** React 19 · TypeScript · Vite 6 · Tailwind CSS v4 · TanStack Query v5 · React Router v7 · Vitest + RTL · Playwright E2E
- **Despliegue:** Docker Compose multi-stage (PostgreSQL 18 Alpine + Spring Boot JRE 21 no-root + Nginx 1.27 Alpine + Ollama opcional) + Blueprint `render.yaml`
- **Módulos funcionales:** Empleados · Marcaciones · Novedades · Reportes e IA · Auditoría
- **Ámbitos de apoyo de IA:** Diseño de base de datos en 3FN y generación de reportes ejecutivos de solo lectura

---

## Estructura del Repositorio

```text
├── backend/                          # API REST Java 21 + Spring Boot 3.4.3 + Dockerfile multi-stage
│   ├── src/main/java/com/asistencia/ # Módulos: auth, sistema, departamento, empleado, turno, festivo, tiponovedad, asistencia, novedad, reporte, auditoria
│   ├── src/main/resources/
│   │   ├── application.yml           # Configuración por variables de entorno
│   │   └── db/migration/             # Migraciones Flyway (V1 esquema 3FN, V2 catálogo/usuarios, V3 histórico demo)
│   ├── src/test/java/com/asistencia/ # 30 pruebas de integración contra PostgreSQL 18 real
│   └── .env.example                  # Plantilla de variables locales (copiar a backend/.env)
├── frontend/                         # SPA React + TypeScript + Vite + Tailwind CSS v4 + Nginx Dockerfile
│   ├── src/                          # api, auth, components, hooks, pages, types y 12 pruebas Vitest/RTL
│   ├── e2e/                          # 7 pruebas funcionales E2E y responsividad con Playwright
│   ├── nginx.conf                    # Proxy reverso /api, /swagger-ui, /actuator/health y SPA fallback
│   └── playwright.config.ts
├── docker-compose.yml                # Pila completa en contenedores (postgres + backend + frontend + ollama opcional)
├── .env.docker.example               # Plantilla de variables para Docker Compose
├── render.yaml                       # Blueprint declarativo para despliegue en nube (Render)
└── docs/
    ├── sprint-1/
    │   └── SRS-Sistema-Control-Asistencia.pdf
    ├── sprint-2/
    │   ├── control_asistencia.sql
    │   └── api-endpoints.md
    ├── sprint-3/
    │   └── api-endpoints-completo.md
    └── sprint-4/
        ├── guia-despliegue.md
        ├── pruebas-funcionales-y-usabilidad.md
        ├── uso-responsable-ia.md
        └── guia-sustentacion.md
```

---

## Documentación por Sprint

- **Sprint 1 — Análisis y Diseño:** [SRS-Sistema-Control-Asistencia.pdf](docs/sprint-1/SRS-Sistema-Control-Asistencia.pdf)
- **Sprint 2 — Backend REST y Base de Datos:** [api-endpoints.md](docs/sprint-2/api-endpoints.md) · [control_asistencia.sql](docs/sprint-2/control_asistencia.sql) · Migraciones Flyway ([V1](backend/src/main/resources/db/migration/V1__init_schema.sql), [V2](backend/src/main/resources/db/migration/V2__seed_data.sql), [V3](backend/src/main/resources/db/migration/V3__seed_operational_demo.sql))
- **Sprint 3 — Aplicación Integrada:** [api-endpoints-completo.md](docs/sprint-3/api-endpoints-completo.md)
- **Sprint 4 — Pruebas, Despliegue, IA y Sustentación:**
  - [Guía de Despliegue (Docker Compose y Render)](docs/sprint-4/guia-despliegue.md)
  - [Informe de Pruebas Funcionales E2E, Usabilidad y Correcciones](docs/sprint-4/pruebas-funcionales-y-usabilidad.md)
  - [Uso Responsable y Documentado de IA](docs/sprint-4/uso-responsable-ia.md)
  - [Guía de Sustentación y Dominio Técnico (Rúbrica 100 pts)](docs/sprint-4/guia-sustentacion.md)

---

## Arranque Rápido en Contenedores (Docker Compose — Recomendado)

```powershell
# 1. Copiar plantilla de variables (personalizar contraseñas/JWT_SECRET en producción)
Copy-Item .env.docker.example .env.docker

# 2. Construir y levantar PostgreSQL 18 + Backend + Frontend Nginx
docker compose --env-file .env.docker up --build -d --wait

# (Opcional) Activar también Ollama local para resúmenes LLM generativos
docker compose --env-file .env.docker --profile ai up --build -d
```

- **Aplicación web (*AsistIA*):** `http://localhost:8085`
- **Swagger UI (OpenAPI 3):** `http://localhost:8085/swagger-ui/index.html`
- **Healthcheck Actuator:** `http://localhost:8085/actuator/health`

---

## Ejecución Local de Desarrollo y Pruebas

### Backend (Java 21 + PostgreSQL 18 local)
```powershell
cd backend
# Copiar backend/.env.example -> backend/.env con tus credenciales locales
.\mvnw.cmd -B test            # 30 pruebas de integración contra PostgreSQL 18
.\mvnw.cmd spring-boot:run    # API en http://localhost:8080
```

### Frontend (Node 20+ + Vite)
```powershell
cd frontend
npm install
npm test                      # 12 pruebas de integración Vitest + RTL
npm run build                 # Compilación TypeScript + bundle Vite
npm run dev                   # SPA en http://localhost:5173 (proxy /api -> :8080)

# Pruebas E2E Playwright contra el stack desplegado (por defecto http://127.0.0.1:8085)
npm run test:e2e
```

Consulta las cuentas semilla de desarrollo (`Admin123*`), roles RBAC y guion de demostración en [docs/sprint-4/guia-sustentacion.md](docs/sprint-4/guia-sustentacion.md).
