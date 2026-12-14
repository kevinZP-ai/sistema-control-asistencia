# Sistema de Control de Asistencia

Aplicativo web para el registro de **entrada y salida** (con fecha y hora exacta oficial del servidor, sin tiempo de tolerancia), detección automática de retardos y ausencias (excluyendo días festivos), gestión formal de novedades y generación de reportes operativos y ejecutivos asistidos por IA.

- **Stack tecnológico:** Java 21 LTS · Spring Boot 3.4.3 · Spring Security (JWT + RBAC) · Spring Data JPA · Flyway · PostgreSQL 18 · OpenAPI 3 (Swagger UI)
- **Ámbitos de apoyo de IA:** Diseño de base de datos y generación de reportes

---

## Estructura del Repositorio

```text
├── backend/                          # API REST en Java 21 + Spring Boot 3.4.3 (Maven Wrapper)
│   ├── src/main/java/com/asistencia/ # Módulos: auth, auditoria, departamento, empleado, turno, festivo, tiponovedad, config, common
│   ├── src/main/resources/
│   │   ├── application.yml           # Configuración base (lee variables desde backend/.env)
│   │   └── db/migration/             # Migraciones Flyway (V1__init_schema.sql y V2__seed_data.sql)
│   ├── src/test/java/com/asistencia/ # 22 pruebas de integración contra PostgreSQL 18 real
│   └── .env.example                  # Plantilla de variables de entorno (copiar a backend/.env)
└── docs/
    ├── sprint-1/
    │   └── SRS-Sistema-Control-Asistencia.pdf
    └── sprint-2/
        ├── control_asistencia.sql    # Script SQL consolidado (13 tablas 3FN + datos semilla)
        └── api-endpoints.md          # Documentación de endpoints REST, RBAC, payloads y errores
```

---

## Documentación por Sprint

### Sprint 1 — Análisis y Diseño
- **Especificación de Requisitos de Software (SRS — PDF):** [docs/sprint-1/SRS-Sistema-Control-Asistencia.pdf](docs/sprint-1/SRS-Sistema-Control-Asistencia.pdf)

### Sprint 2 — Backend REST y Base de Datos PostgreSQL
- **Documentación de Endpoints REST y RBAC:** [docs/sprint-2/api-endpoints.md](docs/sprint-2/api-endpoints.md)
- **Script SQL consolidado (PostgreSQL 18 — 13 tablas en 3FN + semillas):** [docs/sprint-2/control_asistencia.sql](docs/sprint-2/control_asistencia.sql)
- **Migraciones automáticas Flyway:** [V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql) y [V2__seed_data.sql](backend/src/main/resources/db/migration/V2__seed_data.sql)

---

## Ejecución Local del Backend

### 1. Requisitos previos
- **Java 21 LTS** (`java -version`)
- **PostgreSQL 18** ejecutándose en `localhost:5432` con la base de datos `control_asistencia` (y `control_asistencia_test` para pruebas), ambas con la extensión `btree_gist`.

### 2. Configurar variables de entorno
Copia `backend/.env.example` a `backend/.env` (archivo ignorado por Git) y define tus credenciales locales de PostgreSQL y `JWT_SECRET`.

### 3. Ejecutar pruebas y levantar la API
```powershell
cd backend

# Ejecutar la suite completa de integración (22 pruebas contra PostgreSQL 18)
.\mvnw.cmd -B test

# Arrancar el servidor (ejecuta migraciones Flyway V1 y V2 automáticamente)
.\mvnw.cmd spring-boot:run
```

### 4. Probar endpoints en Swagger UI
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI 3 JSON:** `http://localhost:8080/v3/api-docs`

Consulta las cuentas semilla de desarrollo (`Admin123*`) y los ejemplos de petición en [docs/sprint-2/api-endpoints.md](docs/sprint-2/api-endpoints.md).
