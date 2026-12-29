# Informe de Pruebas Funcionales, Usabilidad y Corrección de Errores — Sprint 4

**Proyecto:** Sistema de Control de Asistencia (*AsistIA — Control Empresarial*)  
**Entorno verificado:** Contenedores Docker Compose (`postgres:18-alpine` + `backend` Java 21 / Spring Boot 3.4.3 + `frontend` Nginx 1.27 Alpine en `http://127.0.0.1:8085`) + suites locales Maven/Vitest.

---

## 1. Resumen Ejecutivo de Calidad

| Capa de prueba | Herramienta | Entorno real | Casos ejecutados | Resultado |
|---|---|---|---|---|
| **Integración Backend + BD** | JUnit 5 + MockMvc + Spring Boot Test | PostgreSQL 18.6 real (`control_asistencia_test`, Flyway `V1`–`V3`) | **30** pruebas en 13 suites | **30/30 VERDE (100%)** |
| **Integración Frontend SPA** | Vitest 3.2 + React Testing Library + jsdom | Componentes, guardias RBAC, `AuthContext` + `apiRequest` | **12** pruebas en 9 suites | **12/12 VERDE (100%)** |
| **Funcionales E2E y Usabilidad** | Playwright 1.66 + Chromium real | Pila completa Docker (`Nginx -> Spring Boot -> PostgreSQL 18`) | **7** flujos multi-rol | **7/7 VERDE (100%)** |
| **Compilación y Empaquetado** | `tsc -b && vite build` · Docker multi-stage | Imágenes `proyecto-pinto-backend` y `proyecto-pinto-frontend` | 2 imágenes + `docker compose config` | **0 errores · 3/3 servicios `healthy`** |

---

## 2. Matriz de Pruebas Funcionales E2E (Playwright — [mvp-flujos.spec.ts](../../frontend/e2e/mvp-flujos.spec.ts))

| # | Flujo verificado | Requisitos | Rol(es) | Evidencia verificada en navegador real | Estado |
|---|---|---|---|---|---|
| **E2E-01** | Autenticación, credenciales inválidas, persistencia tras recarga `F5` y protección RBAC | `RF-01`, `RF-02`, `RNF-04` | `EMPLEADO` | Alerta `role="alert"` ante clave incorrecta; recarga `F5` conserva sesión sin `401` espurio; intento de acceso a `/auditoria` y `/panel-diario` redirige automáticamente a `/mi-marcacion`. | **PASS (3.4s)** |
| **E2E-02** | Portal Empleado: reloj oficial del servidor, marcación real de `ENTRADA` e historial exacto | `RF-08`..`RF-11` | `EMPLEADO` | Muestra `Turno Administrativo (08:00 – 17:00, 0 tolerancia)`, registra `ENTRADA` real en PostgreSQL 18, transiciona a `Registrar Salida` y muestra el registro en `/mi-historial`. | **PASS (1.5s)** |
| **E2E-03** | Acotamiento por departamento y segregación de funciones en Novedades | `RF-12`, `RF-16` | `SUPERVISOR` | `/panel-diario` muestra únicamente equipo de Tecnología (`Carlos Ramírez`, `Mateo Vargas`) ocultando RR.HH.; en `/novedades`, su propia solicitud pendiente bloquea auto-aprobación con aviso explícito. | **PASS (1.8s)** |
| **E2E-04** | Panel Diario, Ajuste Auditado, Organización (4 pestañas) y Novedad con soporte PDF + Aprobación | `RF-03`..`RF-07`, `RF-13`, `RF-15`..`RF-17` | `ADMIN_RRHH` | Modal de ajuste rechaza motivo `< 10` caracteres; las 4 pestañas de `/organizacion` y SlideOver de historial de turnos cargan correctamente; validación cliente `horaSalida <= horaEntrada` sin campo de tolerancia; rechazo de novedad exige comentario; radicación con archivo PDF real (`%PDF-1.4`) en volumen Docker `uploads_data`, previsualización habilitada y aprobación moviendo la solicitud a `Aprobadas`. | **PASS (5.9s)** |
| **E2E-05** | Reportes KPIs, Asistente IA con degradación elegante, exportación CSV/PDF e Historial | `RF-18`..`RF-22` | `ADMIN_RRHH` | Render de 4 KPIs (`84.6%` puntualidad, `1.9%` ausentismo), barras por departamento y gráfica SVG semanal; chip *"Resumen ejecutivo para gerencia"* genera resumen con etiqueta `fallback-analitico-local`; descarga real verificada de `.csv` y `.pdf`; registro trazable en *Historial de reportes*. | **PASS (8.4s)** |
| **E2E-06** | Bitácora inmutable de Auditoría JSONB y visor antes/después | `RNF-09` | `ADMIN_SISTEMA` | Acceso exclusivo a `/auditoria`, listado de eventos reales (`NOVEDADES #4 APROBAR/CREAR`) y despliegue de paneles `Datos anteriores` y `Datos nuevos` formateados en JSON. | **PASS (1.5s)** |
| **E2E-07** | Usabilidad y responsividad en escritorio (`1440x900`) y móvil (`390x844`) | `RNF-05`, `RNF-06` | `ADMIN_RRHH` | Cero desbordamiento horizontal (`scrollWidth <= clientWidth + 2`) en `/panel-diario`, `/organizacion`, `/novedades` y `/reportes` en ambos viewports; apertura y cierre funcional del menú hamburguesa móvil. | **PASS (8.1s)** |

---

## 3. Evaluación Heurística de Usabilidad (Nielsen)

| Heurística | Verificación realizada sobre el MVP | Cumplimiento |
|---|---|---|
| **1. Visibilidad del estado del sistema** | Reloj oficial sincronizado en cabecera, estados semánticos con color + texto (`StatusBadge`), indicadores de carga y toasts inmediatos tras cada acción. | Cumple |
| **2. Correspondencia con el mundo real** | Terminología laboral en español colombiano (Turnos, Retardos sin tolerancia, Novedades, Días Festivos, Soportes EPS, `DD/MM/YYYY HH:mm:ss`). | Cumple |
| **3. Control y libertad del usuario** | Modales y SlideOvers cerrables con `Escape` o botón explícito; cancelación de solicitudes propias en estado `PENDIENTE`; filtros reversibles. | Cumple |
| **4. Consistencia y estándares** | Paleta *AsistIA* unificada (navy `#1E3A8A`, acento violeta solo para IA), `tabular-nums` en todas las cifras/horas y barra lateral consistente por rol. | Cumple |
| **5. Prevención de errores** | Validación cliente inmediata antes de enviar peticiones (`horaSalida > horaEntrada`, extensión y tamaño ≤ 5 MB del adjunto, motivo ≥ 10 caracteres, comentario obligatorio al rechazar, ocultamiento de botones no autorizados por rol). | Cumple |
| **6. Reconocimiento antes que recuerdo** | Chips de sugerencia en el Asistente IA, badges con conteos en pestañas de Novedades y Organización, y avisos contextuales de sincronización `JUSTIFICADO`. | Cumple |
| **7. Flexibilidad y eficiencia de uso** | Acceso rápido a nueva solicitud desde *Mi Marcación* (`?nueva=1`), filtros combinables y exportación directa a CSV/PDF desde la cabecera. | Cumple |
| **8. Diseño estético y minimalista** | Fiel a los 6 mockups aprobados en Sprint 1, sin ruido visual ni elementos redundantes; jerarquía clara de KPIs -> filtros -> detalle. | Cumple |
| **9. Diagnóstico y recuperación de errores** | Mensajes claros ante `400`, `403`, `409` (enfriamiento/solapamiento) y `423` (bloqueo 15 min tras 5 intentos fallidos) traducidos desde `ApiError`. | Cumple |
| **10. Accesibilidad y responsividad** | Contraste AA, etiquetas `<label htmlFor>` en todos los formularios, roles ARIA (`tablist`, `tab`, `dialog`, `alert`), foco visible y soporte móvil `390px`. | Cumple |

---

## 4. Registro de Defectos Detectados y Corregidos

### Detectados en revisión técnica (Sprint 3) y verificados en navegador real (Sprint 4)
1. **Race condition en `AuthContext` al recargar `F5`:** `configureApiAuth` se registraba en `useEffect` (después de los hijos), causando `401` espurios al recargar. **Corrección:** registro síncrono con `sessionRef` + limpieza de caché `QueryClient` en `login`/`logout`, verificado por `AuthContext.test.tsx` y `E2E-01`.
2. **Ajuste auditado `SALIDA` sin `ENTRADA` previa:** podía crear un estado `PRESENTE` corrupto. **Corrección:** bloqueo con `409 Conflict` y preservación de `INCOMPLETO` al ajustar solo entrada (`AsistenciaIntegrationTest`).
3. **Subconteo de retardos en jornadas `INCOMPLETO`:** se unificó el criterio `fechaHoraEntrada != null && minutosRetardo > 0` en `ReporteService` y `PanelDiario`.
4. **Frontera del enfriamiento de 60s y fecha UTC en `MiHistorialPage`:** se corrigió `> :desde` en `MarcacionRepository` y se usó fecha oficial `America/Bogota` en `MiHistorialPage`.
5. **Botones de cancelar / auto-aprobar en `NovedadesPage`:** se expuso `solicitanteUsuarioId` en `NovedadResponse` para ocultar acciones prohibidas y mostrar aviso de segregación a supervisores (`E2E-03`).

### Detectados durante el despliegue Docker y pruebas visuales/E2E (Sprint 4)
6. **Cambio de montaje en `postgres:18-alpine`:** PostgreSQL 18 exige montar el volumen en `/var/lib/postgresql` en lugar de `/var/lib/postgresql/data`. **Corrección:** actualizado en `docker-compose.yml` y verificado con `postgres` en estado `healthy`.
7. **Encapsulamiento de red y puerto por defecto:** se cambió el backend de `ports` a `expose: ["8080"]` detrás de Nginx y se publicó el frontend en `FRONTEND_PORT=8085` evitando colisiones con otros servicios locales.
8. **Pulido visual detectado en capturas E2E:** corrección de pluralización (`"1 caso"` vs `"2 casos"`) y acortamiento de etiquetas de opciones `"Todos"` en los selectores de `ReportesIaPage` para evitar truncamiento de texto, más ajuste de ancho (`w-56`) en el buscador de `NovedadesPage`.

---

## 5. Cómo Re-ejecutar las Pruebas

```powershell
# 1. Backend (30 pruebas de integración contra PostgreSQL 18)
cd backend
.\mvnw.cmd -B test

# 2. Frontend (12 pruebas unitarias/integración + build TypeScript/Vite)
cd ..\frontend
npm test
npm run build

# 3. E2E Playwright contra la pila real en Docker (requiere docker compose up -d)
$env:E2E_BASE_URL = "http://127.0.0.1:8085"
npm run test:e2e
```
