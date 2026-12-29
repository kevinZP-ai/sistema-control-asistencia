# Uso Responsable y Documentado de Inteligencia Artificial

**Proyecto:** Sistema de Control de Asistencia (*AsistIA — Control Empresarial*)  
**Criterio de rúbrica cubierto:** Uso responsable y documentado de IA (5 / 100 puntos)

---

## 1. Alcance Autorizado de la IA en el Proyecto

De acuerdo con la especificación del proyecto, la Inteligencia Artificial se integra de manera acotada, auditable y con propósito claro en **dos ámbitos exclusivos**:

1. **Diseño de Base de Datos (Fase de Análisis y Modelado — Sprints 1 y 2):**
   - Apoyo en el diseño del modelo Entidad-Relación y su normalización en **Tercera Forma Normal (3FN)** con **13 tablas de dominio** (`usuarios`, `departamentos`, `empleados`, `turnos`, `turno_dias`, `empleado_turnos`, `dias_festivos`, `tipos_novedad`, `asistencia_diaria`, `marcaciones`, `novedades`, `reportes_generados` y `auditoria_eventos`, más la tabla técnica `flyway_schema_history` administrada por Flyway).
   - Diseño de restricciones declarativas fuertes a nivel de motor PostgreSQL 18: exclusión temporal de turnos solapados con extensión **`btree_gist`** (`EXCLUDE USING gist`), borrado lógico en entidades maestras, inmutabilidad *append-only* en `marcaciones` y validación de integridad referencial (`ddl-auto: validate`).
   - Revisión humana obligatoria: cada tabla, llave foránea, índice y migración ([V1__init_schema.sql](../../backend/src/main/resources/db/migration/V1__init_schema.sql), [V2__seed_data.sql](../../backend/src/main/resources/db/migration/V2__seed_data.sql) y [V3__seed_operational_demo.sql](../../backend/src/main/resources/db/migration/V3__seed_operational_demo.sql)) fue validada contra PostgreSQL 18 real y probada mediante 30 pruebas de integración.

2. **Generación de Reportes Ejecutivos de Asistencia (Tiempo de Ejecución — Sprints 3 y 4):**
   - Asistente ejecutivo de **solo lectura** expuesto en `POST /api/v1/reportes/resumen-ia` e integrado en el *Panel Diario* y en *Reportes e IA* (`ReportesIaPage`).
   - Consume un modelo local mediante **Ollama** (`llama3.2` configurable por `OLLAMA_MODEL`), ejecutándose en la red local o dentro de Docker (`profiles: ["ai"]`).

---

## 2. Arquitectura Anti-Alucinación (*Grounded Read-Only AI*)

Uno de los principales riesgos de usar LLMs en sistemas de gestión de talento humano es la invención de cifras o la ejecución de consultas no autorizadas. El diseño de `ReporteService` + `OllamaClient` elimina ambos riesgos de raíz:

```mermaid
flowchart LR
    U["Usuario autorizado (RR.HH. / Supervisor / Admin TI)"] -->|"Filtros + prompt"| C["ReporteController (JWT + RBAC)"]
    C --> S["ReporteService"]
    S -->|"1. Cálculo determinístico (JPQL/SQL)"| PG[("PostgreSQL 18")]
    PG -->|"KPIs exactos + por departamento"| S
    S -->|"2. Prompt cerrado solo con agregados verificados"| OL["OllamaClient (local, timeout 12s)"]
    OL -->|"Texto redactado"| S
    OL -.->|"Si no responde / deshabilitado"| FB["Motor analítico determinístico local"]
    S -->|"3. Persiste auditoría en reportes_generados"| PG
    S -->|"4. Resumen + modeloIa + KPIs reales"| U
```

### Salvaguardas técnicas implementadas en código
- **Cero acceso directo a SQL:** el modelo LLM **nunca** recibe credenciales de base de datos ni genera sentencias SQL (`SELECT`/`UPDATE`/`DELETE`).
- **Cifras 100% calculadas en PostgreSQL/Java:** `porcentajePuntualidad`, `tasaAusentismo`, `jornadasEsperadas`, `totalRetardos`, `totalAusencias`, `diasFestivosExcluidos` y el desglose por departamento se calculan de forma determinística antes de invocar al modelo y se inyectan como datos cerrados en el prompt con la instrucción explícita de **no inventar valores adicionales** ([ReporteService.java](../../backend/src/main/java/com/asistencia/reporte/ReporteService.java)).
- **Respeta estrictamente RBAC:** antes de construir el contexto, `ReporteService` acota los datos a los departamentos supervisados cuando el solicitante tiene rol `SUPERVISOR` y bloquea con `403 Forbidden` al rol `EMPLEADO`.

---

## 3. Privacidad y Protección de Datos Laborales

- **Procesamiento 100% local:** al apoyarse en Ollama local (`http://localhost:11434` o contenedor `ollama:11434`), ningún dato de empleados ni indicadores internos sale hacia servicios de terceros en la nube.
- **Minimización de datos personales (PII):** el prompt enviado a Ollama contiene únicamente agregados estadísticos del rango consultado (totales, porcentajes y promedios por departamento); **no incluye** números de documento de identidad, correos electrónicos, teléfonos, contraseñas ni contenido de soportes médicos (incapacidades EPS).
- **Límite de entrada:** `ResumenIaRequest` y la interfaz restringen `promptUsuario` a un máximo de 500 caracteres.

---

## 4. Transparencia, Disponibilidad y Degradación Elegante

- **Etiquetado explícito en interfaz:** el módulo *Asistente de Reportes IA* muestra permanentemente la insignia *"Solo lectura · Datos reales verificados"* y, en cada resumen generado, la etiqueta exacta del motor utilizado (`llama3.2` o `fallback-analitico-local`).
- **Sin punto único de fallo:** si Ollama no está encendido, supera el `timeout` (`12s`) o se desactiva (`AI_ENABLED=false`), `OllamaClient` retorna vacío y `ReporteService` construye un resumen ejecutivo estructurado directamente desde las métricas reales de PostgreSQL, respondiendo **`HTTP 200 OK`** con `iaLlmDisponible: false` y `modeloIa: "fallback-analitico-local"`, informando al usuario mediante toast y badge visible.

---

## 5. Supervisión Humana y Trazabilidad

- **Auditoría completa:** cada solicitud al asistente queda persistida en la tabla `reportes_generados` con `solicitado_por`, `departamento_id`, `tipo_reporte`, `parametros_filtro`, `generado_con_ia = true`, `prompt_usuario`, `resumen_ia`, `modelo_ia` y `creado_en`, consultable en la pestaña *Historial de reportes*.
- **Human-in-the-Loop:** la IA únicamente redacta y sintetiza tendencias; **ninguna** acción crítica del sistema (aprobación/rechazo de novedades, ajustes auditados de marcación, inactivación de empleados o cierre disciplinario) es ejecutada automáticamente por la IA. Todas las decisiones administrativas requieren intervención humana autenticada y quedan registradas en `auditoria_eventos`.
