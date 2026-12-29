# Guía de Despliegue en Servidor — *AsistIA (Control Empresarial)*

**Sprint:** 4 — Pruebas y Despliegue  
**Arquitectura desplegable:** PostgreSQL 18 + Spring Boot 3.4.3 (Java 21) + SPA React/Vite detrás de Nginx + Ollama local opcional

---

## 1. Arquitectura de Contenedores (`docker-compose.yml`)

```mermaid
flowchart LR
    U["Navegador Web (Usuario)"] -->|"HTTP :8085"| N["Contenedor frontend (Nginx 1.27 Alpine)"]
    N -->|"Archivos estáticos SPA"| U
    N -->|"/api/* · /swagger-ui · /actuator/health"| B["Contenedor backend (Spring Boot 3.4.3 / JRE 21)"]
    B -->|"JDBC + Flyway V1..V3"| PG[("Contenedor postgres (PostgreSQL 18 Alpine + pg_data)")]
    B -->|"Soportes PDF/JPG/PNG ≤ 5 MB"| VOL[("Volumen uploads_data")]
    B -.->|"Opcional (profile: ai)"| OL["Contenedor ollama (llama3.2)"]
```

### Decisiones técnicas aplicadas en producción
- **Builds multi-stage:** `backend/Dockerfile` compila con `eclipse-temurin:21-jdk-alpine` y ejecuta en `eclipse-temurin:21-jre-alpine` bajo el usuario no-root `appuser`; `frontend/Dockerfile` compila con `node:22-alpine` y entrega los artefactos estáticos en `nginx:1.27-alpine`.
- **Migraciones automáticas idempotentes:** Al arrancar, Spring Boot ejecuta Flyway (`V1__init_schema.sql`, `V2__seed_data.sql`, `V3__seed_operational_demo.sql`) contra PostgreSQL 18 con `ddl-auto: validate` y extensión `btree_gist`.
- **Proxy reverso unificado:** `frontend/nginx.conf` sirve la SPA con `try_files $uri $uri/ /index.html` y enruta `/api/`, `/actuator/health`, `/swagger-ui` y `/v3/api-docs` al servicio interno `backend:8080`, eliminando problemas de CORS en despliegue contenedorizado.
- **Healthchecks encadenados:** `postgres` (`pg_isready`) -> `backend` (`/actuator/health` = `UP`) -> `frontend` (`/healthz` = `ok`).
- **Persistencia:** Volúmenes nombrados `pg_data` (base de datos), `uploads_data` (soportes documentales de novedades) y `ollama_data` (modelos IA).

---

## 2. Opción A — Despliegue en Servidor con Docker Compose (Recomendado)

### Requisitos previos
- Docker Engine 24+ y Docker Compose v2/v5 (`docker compose version`).
- Puerto libre `8085` (punto de entrada único Nginx para frontend, API REST, Swagger UI y healthcheck; ni PostgreSQL ni Spring Boot se exponen directamente fuera de la red Docker). Configurable vía `FRONTEND_PORT` en `.env.docker`.

### Paso 1: Configurar variables de entorno
```bash
cp .env.docker.example .env.docker
```
Edita `.env.docker` y reemplaza al menos `POSTGRES_PASSWORD` y `JWT_SECRET` (clave Base64 de 32+ bytes, por ejemplo generada con `openssl rand -base64 48`).

### Paso 2: Construir y levantar la pila base (`postgres` + `backend` + `frontend`)
```bash
docker compose --env-file .env.docker up --build -d --wait
```

### Paso 3 (Opcional): Activar el motor LLM local Ollama (`llama3.2`)
```bash
docker compose --env-file .env.docker --profile ai up --build -d
docker compose --env-file .env.docker exec ollama ollama pull llama3.2
```
> Si no se activa el perfil `ai`, el Asistente de Reportes IA opera de forma transparente con el motor analítico determinístico local (`fallback-analitico-local`, HTTP `200 OK`).

### Paso 4: Verificar estado de los servicios
```bash
docker compose --env-file .env.docker ps
curl -s http://localhost:8085/actuator/health
```
Accesos disponibles:
- **Aplicación web (*AsistIA*):** `http://localhost:8085`
- **Swagger UI (OpenAPI 3):** `http://localhost:8085/swagger-ui/index.html`
- **Healthcheck Backend:** `http://localhost:8085/actuator/health`

### Paso 5: Detener servicios
```bash
# Detener conservando base de datos y soportes
docker compose --env-file .env.docker down

# Detener y eliminar volúmenes (reinicio limpio)
docker compose --env-file .env.docker down -v
```

---

## 3. Opción B — Despliegue en Nube con Render (`render.yaml`)

El archivo `render.yaml` en la raíz del repositorio provee un Blueprint declarativo listo para importar en Render:
1. Conectar el repositorio GitHub `kevinZP-ai/sistema-control-asistencia` en Render -> **New Blueprint Instance**.
2. Completar las variables marcadas `sync: false`:
   - `DB_URL`: cadena JDBC de la instancia `asistia-db` (`jdbc:postgresql://<host>:5432/control_asistencia`).
   - `JWT_SECRET`: clave Base64 de al menos 256 bits.
   - `CORS_ALLOWED_ORIGINS`: URL HTTPS del sitio estático (`https://asistia-frontend.onrender.com`).
   - `VITE_API_BASE_URL` (en `asistia-frontend`): URL HTTPS del backend (`https://asistia-backend.onrender.com`).
3. **Consideraciones transparentes del plan gratuito en nube:**
   - El sistema de archivos local del contenedor (`/app/uploads/novedades`) es efímero tras reinicios en el tier gratuito (para persistencia en la nube se recomienda adjuntar un disco persistente o almacenamiento de objetos S3/GCS).
   - `AI_ENABLED` se configura en `false` por defecto para responder instantáneamente con `fallback-analitico-local` sin depender de un servidor Ollama externo.

---

## 4. Lista de Verificación de Seguridad en Producción
- [ ] Reemplazar contraseñas de las cuentas semilla (`Admin123*`) antes de exponer a Internet.
- [ ] Configurar `JWT_SECRET` único de al menos 256 bits (Base64) sin subir `.env` ni `.env.docker` al repositorio.
- [ ] Restringir `CORS_ALLOWED_ORIGINS` exclusivamente al dominio productivo HTTPS.
- [ ] Terminar TLS/HTTPS en un balanceador o reverse proxy (Caddy/Nginx/Cloudflare) delante del puerto `80`.
- [ ] Programar respaldos automáticos de `pg_data` (`pg_dump`) y del volumen `uploads_data`.
