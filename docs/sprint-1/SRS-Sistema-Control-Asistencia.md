# Especificación de Requisitos de Software (SRS)
## Sistema de Control de Asistencia

| Campo | Detalle |
|---|---|
| **Código del Documento** | `SRS-SCA-001` |
| **Versión** | `1.0` |
| **Estándar de Referencia** | IEEE 830 / ISO/IEC/IEEE 29148 |
| **Fecha** | 7 de diciembre de 2026 |
| **Tecnología Prevista** | Java Spring Boot y PostgreSQL |
| **Ámbitos de Apoyo de IA** | Diseño de base de datos y generación de reportes |
| **Repositorio GitHub** | [https://github.com/kevinZP-ai/sistema-control-asistencia](https://github.com/kevinZP-ai/sistema-control-asistencia) |
| **Estado** | Línea base consolidada — Lista para implementación |

---

## Tabla de Contenido

1. [Planteamiento del Proyecto e Introducción](#1-planteamiento-del-proyecto-e-introducción)
   - [1.1 Propósito del documento](#11-propósito-del-documento)
   - [1.2 Contexto y justificación del proyecto](#12-contexto-y-justificación-del-proyecto)
   - [1.3 Objetivos del proyecto (General y Específicos)](#13-objetivos-del-proyecto-general-y-específicos)
   - [1.4 Definiciones, acrónimos y abreviaturas](#14-definiciones-acrónimos-y-abreviaturas)
   - [1.5 Suposiciones y reglas base del proyecto](#15-suposiciones-y-reglas-base-del-proyecto)
2. [Identificación del Problema y Solución mediante el Aplicativo Web](#2-identificación-del-problema-y-solución-mediante-el-aplicativo-web)
   - [2.1 Planteamiento e identificación del problema](#21-planteamiento-e-identificación-del-problema)
   - [2.2 Propuesta de solución a través del aplicativo web](#22-propuesta-de-solución-a-través-del-aplicativo-web)
   - [2.3 Perfiles de usuario y contexto de uso](#23-perfiles-de-usuario-y-contexto-de-uso)
   - [2.4 Alcance del sistema y exclusiones (Fuera de Alcance)](#24-alcance-del-sistema-y-exclusiones-fuera-de-alcance)
3. [Requisitos Específicos y Trazabilidad](#3-requisitos-específicos-y-trazabilidad)
   - [3.1 Requisitos Funcionales (RF-01 a RF-22)](#31-requisitos-funcionales-rf-01-a-rf-22)
   - [3.2 Requisitos No Funcionales (RNF-01 a RNF-09)](#32-requisitos-no-funcionales-rnf-01-a-rnf-09)
   - [3.3 Matriz de Trazabilidad](#33-matriz-de-trazabilidad)
4. [Backlog del Producto e Historias de Usuario](#4-backlog-del-producto-e-historias-de-usuario)
   - [4.1 Product Backlog Priorizado](#41-product-backlog-priorizado)
   - [4.2 Detalle de Historias de Usuario (HU-01 a HU-16)](#42-detalle-de-historias-de-usuario-hu-01-a-hu-16)
5. [Modelo de Datos Conceptual y Lógico (Modelo Entidad-Relación)](#5-modelo-de-datos-conceptual-y-lógico-modelo-entidad-relación)
   - [5.1 Diagrama Entidad-Relación (3FN)](#51-diagrama-entidad-relación-3fn)
   - [5.2 Diccionario de entidades, claves y reglas](#52-diccionario-de-entidades-claves-y-reglas)
   - [5.3 Resumen de cardinalidades](#53-resumen-de-cardinalidades)
   - [5.4 Justificación de decisiones de diseño no evidentes](#54-justificación-de-decisiones-de-diseño-no-evidentes)
6. [Diagramas UML del Sistema](#6-diagramas-uml-del-sistema)
   - [6.1 Diagrama de Casos de Uso](#61-diagrama-de-casos-de-uso)
   - [6.2 Diagrama de Clases de Dominio](#62-diagrama-de-clases-de-dominio)
   - [6.3 Diagrama de Secuencia — Registro de Entrada y Salida](#63-diagrama-de-secuencia--registro-de-entrada-y-salida)
   - [6.4 Diagrama de Secuencia — Reporte Asistido por IA](#64-diagrama-de-secuencia--reporte-asistido-por-ia)
   - [6.5 Diagramas de Estados — Novedad y Asistencia Diaria](#65-diagramas-de-estados--novedad-y-asistencia-diaria)
   - [6.6 Diagrama de Componentes / Arquitectura Lógica](#66-diagrama-de-componentes--arquitectura-lógica)
7. [Prototipos Visuales de Referencia (Mockups)](#7-prototipos-visuales-de-referencia-mockups)
8. [Decisiones Operativas y Técnicas Confirmadas](#8-decisiones-operativas-y-técnicas-confirmadas)

---

## 1. Planteamiento del Proyecto e Introducción

### 1.1 Propósito del documento

Esta **Especificación de Requisitos de Software (SRS)** establece la línea base técnica y funcional del proyecto **Sistema de Control de Asistencia**, sirviendo como contrato de referencia verificable para las fases de diseño físico, desarrollo y pruebas.

### 1.2 Contexto y justificación del proyecto

El control de asistencia del talento humano es un proceso operativo clave para conocer la disponibilidad real de los equipos, sustentar el cumplimiento de horarios, respaldar permisos e incapacidades y proveer insumos confiables a la gestión administrativa y de nómina.

Para modernizar este proceso en organizaciones pequeñas y medianas, el proyecto propone un **aplicativo web centralizado** sobre **Java Spring Boot** y **PostgreSQL**, integrando apoyo de **Inteligencia Artificial (IA)** en dos puntos específicos: el diseño del modelo de datos relacional y la generación asistida de reportes ejecutivos de solo lectura.

### 1.3 Objetivos del proyecto (General y Específicos)

- **Objetivo General:** Diseñar y desarrollar un aplicativo web de control de asistencia que centralice el registro veraz de entrada y salida de empleados, la gestión formal de novedades, la detección oportuna de retardos y ausencias (respetando turnos y días festivos) y la generación de reportes operativos y ejecutivos asistidos por IA sobre una arquitectura Java Spring Boot y PostgreSQL.
- **Objetivos Específicos:**
  1. Centralizar la gestión del maestro de empleados, departamentos, supervisores, plantillas de turnos con historial de vigencia y calendario de días festivos.
  2. Garantizar registros confiables de **entrada y salida** con la **fecha y hora exacta oficial del servidor**, aplicando evaluación inmediata de retardos (sin tiempo de tolerancia) y cierre automático de ausencias en días laborables no festivos.
  3. Formalizar el ciclo de vida de las **novedades laborales** (incapacidades, permisos, vacaciones y ajustes) mediante un flujo auditable de solicitud y aprobación sincronizado automáticamente con la asistencia diaria.
  4. Agilizar la toma de decisiones y los cierres administrativos mediante reportes filtrables, cálculo automático de KPIs, exportación a CSV/PDF y un asistente de IA de solo lectura capaz de resumir tendencias reales.

### 1.4 Definiciones, acrónimos y abreviaturas

| Término | Definición |
|---|---|
| **SRS** | *Software Requirements Specification* — Especificación de Requisitos de Software. |
| **RF / RNF** | Requisito Funcional / Requisito No Funcional. |
| **HU** | Historia de Usuario. |
| **ER / 3FN** | Modelo Entidad-Relación / Tercera Forma Normal. |
| **UML** | *Unified Modeling Language* — Lenguaje Unificado de Modelado. |
| **RBAC** | *Role-Based Access Control* — Control de Acceso Basado en Roles. |
| **KPI** | *Key Performance Indicator* — Indicador Clave de Desempeño. |
| **MVP** | *Minimum Viable Product* — Producto Mínimo Viable. |
| **Marcación** | Registro individual e inmutable de `ENTRADA` o `SALIDA` con fecha y hora exacta oficial del servidor. |
| **Novedad** | Solicitud formal (incapacidad, permiso, vacaciones, calamidad o ajuste) sujeta a aprobación que justifica o regulariza la asistencia. |
| **Jornada (`asistencia_diaria`)** | Registro consolidado por empleado y fecha que resume entrada, salida, retardo, tiempo en jornada, estado y novedad vinculada. |

### 1.5 Suposiciones y reglas base del proyecto

El diseño y operación del sistema parten de las siguientes premisas base:

| ID | Premisa / Regla base | Justificación |
|---|---|---|
| **SUP-01** | **Escala PyME** (hasta ~500 empleados) bajo una sola zona horaria oficial. | Permite dimensionar concurrencia realista en la primera versión. |
| **SUP-02** | **Registro web exclusivo de `ENTRADA` y `SALIDA`** con hora oficial del servidor (`YYYY-MM-DD HH:mm:ss`). | Evita alteraciones del reloj local del dispositivo y agiliza el registro diario. |
| **SUP-03** | **Evaluación estricta sin tiempo de tolerancia y respeto de `dias_festivos`.** | Elimina ambigüedades en puntualidad y evita falsas ausencias en festivos. |
| **SUP-04** | **Estructura por departamentos con supervisor asignable.** | Delimita la visibilidad operativa y la aprobación de novedades por área. |
| **SUP-05** | **Acceso autenticado con control por roles (RBAC).** | Protege datos laborales y garantiza responsabilidad individual por acción. |
| **SUP-06** | **Ajustes auditados no destructivos.** | Preserva la integridad histórica y el valor probatorio ante auditorías. |
| **SUP-07** | **Asistente de IA estrictamente de solo lectura** sustentado en cifras reales. | Aporta análisis ejecutivo sin riesgos de SQL arbitrario ni alteración de datos. |

---

## 2. Identificación del Problema y Solución mediante el Aplicativo Web

### 2.1 Planteamiento e identificación del problema

En organizaciones que carecen de un sistema dedicado de control de asistencia, el seguimiento diario depende de registros manuales (formatos físicos en portería, hojas de cálculo compartidas o mensajes informales). Esta operación genera falta de confiabilidad en los horarios registrados, ceguera operativa durante la jornada, extravío de soportes de novedades y cierres administrativos lentos.

**Formulación central del problema:** *¿Cómo centralizar, auditar y automatizar el control de entrada, salida, retardos, ausencias y novedades del personal en una organización, garantizando trazabilidad histórica con fecha y hora exacta y generando reportes oportunos que respalden la gestión operativa y de Recursos Humanos?*

#### Catálogo trazable de problemas identificados

| ID | Problema identificado | Causa raíz | Consecuencia / Impacto |
|---|---|---|---|
| **PROB-01** | **Registro manual vulnerable a errores y alteraciones** | Dependencia de planillas físicas, Excel o reloj local sin validación ni historial de cambios. | Datos poco confiables sobre la jornada real y debilidad probatoria ante reclamos laborales. |
| **PROB-02** | **Detección tardía de retardos y ausencias** | Ausencia de cruce automático diario entre horario asignado, días festivos y registros de entrada. | Imposibilidad de reaccionar oportunamente ante faltas o patrones recurrentes de impuntualidad. |
| **PROB-03** | **Gestión dispersa y no trazable de novedades** | Recepción de permisos e incapacidades por chat o correo sin flujo formal de aprobación ni vínculo con la fecha afectada. | Descuentos erróneos, extravío de soportes médicos/administrativos y reprocesos constantes. |
| **PROB-04** | **Consolidación lenta y rígida de reportes** | Cruce manual de múltiples fuentes en hojas de cálculo cada quincena o mes. | Pérdida de horas administrativas y falta de visibilidad ejecutiva rápida sobre puntualidad y ausentismo. |
| **PROB-05** | **Desactualización de empleados y cambios de turno** | Cambios de horario, ingresos o retiros sin control de vigencias históricas. | Distorsión de indicadores históricos y pérdida de consistencia en la información del personal. |

---

### 2.2 Propuesta de solución a través del aplicativo web

Para resolver integralmente los problemas identificados se propone un **aplicativo web responsive de Control de Asistencia** (Java Spring Boot y PostgreSQL) organizado en cuatro módulos integrados: **Empleados, Turnos y Festivos**, **Marcaciones y Asistencia Diaria**, **Novedades** y **Reportes con apoyo de IA**. La siguiente matriz detalla cómo cada capacidad del aplicativo atiende directamente un problema concreto:

| Problema | Solución implementada en el aplicativo web | Beneficio directo |
|---|---|---|
| `PROB-01` Registro vulnerable | Marcación web autenticada de `ENTRADA` y `SALIDA` (máximo 2 clics) con fecha y hora exacta oficial del servidor, validación anti-duplicado (60 s) y ajustes auditados no destructivos. | Elimina alteraciones de hora local y crea un respaldo laboral íntegro y auditable. |
| `PROB-02` Detección tardía | Evaluación instantánea de retardo (sin tolerancia), tablero diario en tiempo real y cierre automático de ausencias en días laborables excluyendo `dias_festivos`. | Permite a supervisores y RR.HH. conocer el estado real del personal el mismo día. |
| `PROB-03` Novedades dispersas | Bandeja formal de solicitudes (`PENDIENTE`, `APROBADA`, `RECHAZADA`, `CANCELADA`), soporte documental obligatorio según tipo y actualización automática de jornadas a `JUSTIFICADO`. | Cero pérdida de incapacidades o permisos y coherencia automática con la asistencia diaria. |
| `PROB-04` Reportes lentos | Reportes filtrables con KPIs automáticos, exportación CSV/PDF y asistente de IA de solo lectura con resúmenes ejecutivos y degradación elegante. | Reduce horas de consolidación manual a segundos y entrega hallazgos accionables a gerencia. |
| `PROB-05` Datos desactualizados | Maestro centralizado de empleados (con borrado lógico), departamentos, supervisores y asignaciones de turno con historial de vigencias no solapadas. | Garantiza cálculos históricos exactos aun cuando los empleados cambien de área o turno. |

---

### 2.3 Perfiles de usuario y contexto de uso

| ID | Tipo de usuario | Rol organizacional | Necesidades principales | Contexto de uso |
|---|---|---|---|---|
| **USR-01** | **Empleado** | Personal operativo o administrativo sujeto a horario. | Registrar únicamente su **entrada** y **salida** viendo la fecha y hora exacta registrada; consultar su historial propio; solicitar y cancelar novedades. | Inicio y fin de jornada (horas pico), desde computador o navegador móvil. Exige máxima rapidez (`<= 2 clics`). |
| **USR-02** | **Supervisor / Jefe de Área** | Responsable de uno o más departamentos. | Consultar el tablero diario de su equipo; aprobar o rechazar novedades de sus colaboradores con comentarios; generar reportes y resúmenes IA de su área. | Escritorio durante la jornada, especialmente a primera hora y cierres semanales. |
| **USR-03** | **Administrador de RR.HH.** | Responsable de talento humano, horarios y reportes globales. | Administrar empleados, departamentos, turnos, días festivos y tipos de novedad; realizar ajustes auditados; generar reportes consolidados (CSV/PDF) y análisis ejecutivos con IA. | Uso intensivo en escritorio, especialmente en cierres quincenales/mensuales y auditorías. |
| **USR-04** | **Administrador de Sistema (TI)** *(rol técnico)* | Encargado de cuentas, roles, parámetros globales y auditoría. | Gestionar accesos/roles técnicos, parámetros generales y revisar la bitácora de auditoría. | Uso puntual de configuración, soporte y auditoría *(en PyMEs puede asumirlo RR.HH.)*. |

### 2.4 Alcance del sistema y exclusiones (Fuera de Alcance)

Quedan explícitamente **fuera del alcance** de esta versión:

1. **Liquidación de nómina y pagos:** El sistema entrega reportes e insumos de asistencia, pero no liquida salarios, recargos, deducciones ni archivos bancarios.
2. **Hardware biométrico físico:** No contempla integración con lectores de huella, cámaras biométricas dedicadas, tarjetas RFID ni torniquetes.
3. **Marcación de descansos o almuerzos:** El control diario se limita únicamente a **`ENTRADA`** y **`SALIDA`**.
4. **Geolocalización estricta (GPS / geofencing):** No exige coordenadas GPS ni rastreo continuo de ubicación.
5. **Aplicaciones móviles nativas (iOS / Android):** El acceso desde celular se cubrirá con interfaz web responsive.
6. **Multi-empresa (multi-tenant) e integraciones corporativas externas (ERP / SAP / LDAP / SSO):** Reservadas para fases posteriores.

---

## 3. Requisitos Específicos y Trazabilidad

### 3.1 Requisitos Funcionales (`RF-01` a `RF-22`)

#### Módulo 0 — Autenticación y Control de Acceso

| ID | Nombre | Especificación verificable | Origen (Problema / Usuario) |
|---|---|---|---|
| **RF-01** | Autenticación de usuarios | El sistema debe autenticar a los usuarios mediante correo corporativo y contraseña validada contra hash seguro, manteniendo sesión autenticada con expiración configurable y bloqueando temporalmente la cuenta durante 15 minutos tras 5 intentos fallidos consecutivos. | `PROB-01` · `USR-01..04` |
| **RF-02** | Control de acceso por roles (RBAC) | El sistema debe restringir operaciones y visibilidad según el rol: `EMPLEADO` accede solo a su propia información; `SUPERVISOR` accede a sus datos y a los departamentos bajo su supervisión; `ADMIN_RRHH` accede a toda la organización; `ADMIN_SISTEMA` gestiona administración técnica y auditoría. Todo acceso fuera de alcance debe ser denegado (`403 Forbidden`). | `PROB-03`, `PROB-05` · `USR-02`, `USR-03`, `USR-04` |

#### Módulo 1 — Empleados, Departamentos, Turnos y Días Festivos

| ID | Nombre | Especificación verificable | Origen (Problema / Usuario) |
|---|---|---|---|
| **RF-03** | Gestión de departamentos | El sistema debe permitir a `ADMIN_RRHH` crear, consultar, actualizar e inactivar departamentos, validando unicidad de código y nombre, y asignando opcionalmente un empleado activo como supervisor responsable. | `PROB-05` · `USR-02`, `USR-03` |
| **RF-04** | Gestión de empleados | El sistema debe permitir a `ADMIN_RRHH` crear, consultar, buscar (por nombre, apellido, documento, código o departamento), editar e inactivar (borrado lógico con fecha de retiro) empleados, garantizando unicidad de documento de identidad, código interno y correo de usuario asociado. | `PROB-05` · `USR-03` |
| **RF-05** | Gestión de turnos laborales | El sistema debe permitir a `ADMIN_RRHH` crear, editar e inactivar plantillas de turno definiendo nombre único, hora de entrada, hora de salida y los días laborables de la semana (lunes a domingo), sin tiempo de tolerancia adicional. | `PROB-02`, `PROB-05` · `USR-03` |
| **RF-06** | Asignación histórica de turnos | El sistema debe permitir a `ADMIN_RRHH` asignar un turno activo a un empleado especificando `fecha_inicio`; al asignar un nuevo turno, el sistema cerrará automáticamente el turno previo con `fecha_fin = fecha_inicio - 1 día` e impedirá vigencias solapadas para el mismo empleado. | `PROB-02`, `PROB-05` · `USR-03` |
| **RF-07** | Gestión de días festivos | El sistema debe permitir a `ADMIN_RRHH` registrar, consultar, editar y desactivar fechas en el calendario de días festivos (fecha única y nombre/descripción) para excluirlas del control automático de ausencias. | `PROB-02`, `PROB-04` · `USR-03` |

#### Módulo 2 — Marcaciones y Control Diario de Asistencia

| ID | Nombre | Especificación verificable | Origen (Problema / Usuario) |
|---|---|---|---|
| **RF-08** | Registro de entrada y salida con fecha y hora exacta | El sistema debe permitir a un empleado en estado `ACTIVO` registrar únicamente marcaciones de tipo `ENTRADA` y `SALIDA`, tomando obligatoriamente la **fecha y hora exacta oficial del servidor** (`YYYY-MM-DD HH:mm:ss`, ignorando el reloj del dispositivo), mostrando dicha fecha y hora exacta en la confirmación y almacenando origen e IP. | `PROB-01` · `USR-01` |
| **RF-09** | Validación de secuencia y anti-duplicado | El sistema debe impedir registrar una `SALIDA` sin una `ENTRADA` previa en la jornada vigente, impedir una segunda `ENTRADA` abierta el mismo día laboral y rechazar marcaciones repetidas del mismo tipo en una ventana de enfriamiento de 60 segundos. | `PROB-01` · `USR-01` |
| **RF-10** | Evaluación automática de retardo y duración de jornada | Al registrar `ENTRADA`, el sistema debe guardar la fecha y hora exacta de entrada y compararla directamente contra la `hora_entrada` del turno vigente (sin tiempo de tolerancia): si la hora de registro es menor o igual a `hora_entrada`, la jornada queda como `PRESENTE` (`minutos_retardo = 0`); si es estrictamente posterior, queda como `RETARDO` calculando los minutos transcurridos desde `hora_entrada`. Al registrar `SALIDA`, guardará la fecha y hora exacta de salida y calculará la duración total de la jornada. | `PROB-02` · `USR-02`, `USR-03` |
| **RF-11** | Detección automática de ausencias excluyendo festivos | Al cierre diario de la jornada, el sistema debe evaluar a los empleados activos cuyo turno vigente incluya ese día como laboral y cuya fecha **no** figure como activa en `dias_festivos`: si no existe marcación de `ENTRADA`, marcará la jornada como `JUSTIFICADO` cuando exista una novedad `APROBADA` que cubra esa fecha, o como `AUSENTE` en caso contrario. | `PROB-02`, `PROB-03` · `USR-02`, `USR-03` |
| **RF-12** | Consulta de historial y tablero diario con fecha y hora exacta | El sistema debe permitir: (a) a `EMPLEADO`, consultar su historial personal con la **fecha y hora exacta** de cada entrada/salida y su estado diario; (b) a `SUPERVISOR`, visualizar el estado del día de su departamento; y (c) a `ADMIN_RRHH`, consultar el panel consolidado de toda la organización con filtros. | `PROB-02` · `USR-01`, `USR-02`, `USR-03` |
| **RF-13** | Ajustes auditados de marcaciones | El sistema debe permitir a `ADMIN_RRHH` registrar una marcación manual o correctiva (indicando fecha y hora exacta y tipo `ENTRADA` o `SALIDA`) sin eliminar ni sobrescribir el registro original, exigiendo motivo obligatorio (`>= 10` caracteres), guardando referencia a la marcación corregida (si existe), registrando al usuario autorizador y recalculando la jornada afectada. | `PROB-01`, `PROB-03` · `USR-03` |

#### Módulo 3 — Novedades

| ID | Nombre | Especificación verificable | Origen (Problema / Usuario) |
|---|---|---|---|
| **RF-14** | Catálogo de tipos de novedad | El sistema debe permitir a `ADMIN_RRHH` crear, editar e inactivar tipos de novedad (ej. Incapacidad médica, Vacaciones, Permiso remunerado, Permiso no remunerado, Calamidad, Olvido de marcación), indicando si justifica ausencia, si es remunerada, si exige soporte y si requiere aprobación. | `PROB-03` · `USR-03` |
| **RF-15** | Radicación de solicitud de novedad | El sistema debe permitir a un `EMPLEADO` activo crear una solicitud de novedad con tipo, `fecha_inicio`, `fecha_fin` (`>= fecha_inicio`), horas opcionales, motivo y soporte documental (obligatorio si el tipo lo exige), iniciando en estado `PENDIENTE` e impidiendo solapamientos con otras novedades `PENDIENTE` o `APROBADA` del mismo empleado. | `PROB-03` · `USR-01` |
| **RF-16** | Flujo de aprobación, rechazo y cancelación | El sistema debe permitir al `SUPERVISOR` del departamento (o a `ADMIN_RRHH`) pasar una novedad `PENDIENTE` a `APROBADA` o `RECHAZADA`, exigiendo comentario obligatorio al rechazar y registrando aprobador y fecha/hora de resolución. El empleado solicitante podrá cambiarla a `CANCELADA` únicamente mientras esté `PENDIENTE`. | `PROB-03` · `USR-01`, `USR-02`, `USR-03` |
| **RF-17** | Sincronización automática novedad-asistencia | Cuando una novedad cuyo tipo justifique ausencia pase a estado `APROBADA`, el sistema debe actualizar (o crear) automáticamente las jornadas laborables (no festivas) comprendidas entre `fecha_inicio` y `fecha_fin` con estado `JUSTIFICADO` y vínculo directo a dicha novedad. | `PROB-03` · `USR-02`, `USR-03` |

#### Módulo 4 — Reportes y Apoyo de IA

| ID | Nombre | Especificación verificable | Origen (Problema / Usuario) |
|---|---|---|---|
| **RF-18** | Reportes operativos filtrables | El sistema debe permitir a `SUPERVISOR` (su área) y `ADMIN_RRHH` (toda la empresa) generar reportes de asistencia general (con fecha y hora exacta de entrada/salida), retardos, ausencias y novedades filtrados por rango de fechas, departamento, empleado y estado, con paginación. | `PROB-04` · `USR-02`, `USR-03` |
| **RF-19** | Cálculo de KPIs de asistencia | Cada reporte generado debe presentar indicadores agregados del periodo filtrado: total de jornadas laborables esperadas (excluyendo festivos), porcentaje de puntualidad, tasa de ausentismo injustificado, total de retardos y conteo de novedades aprobadas por tipo. | `PROB-02`, `PROB-04` · `USR-02`, `USR-03` |
| **RF-20** | Exportación de reportes (CSV y PDF) | El sistema debe exportar cualquier reporte filtrado en formatos `CSV` (UTF-8 con BOM compatible con Excel) y `PDF` incluyendo título, filtros aplicados, KPIs, detalle con fecha/hora exacta de marcaciones, fecha de emisión y usuario generador. | `PROB-04` · `USR-02`, `USR-03` |
| **RF-21** | Generación de reportes asistida por IA | El sistema debe ofrecer en el módulo de reportes un asistente de IA para `SUPERVISOR` y `ADMIN_RRHH` que: (a) traduzca peticiones en lenguaje natural a filtros/parámetros validados de solo lectura dentro del alcance del rol; y (b) genere un resumen ejecutivo en español (hallazgos, tendencias y alertas) sustentado exclusivamente en las cifras reales consultadas del sistema. | `PROB-04` · `USR-02`, `USR-03` |
| **RF-22** | Historial y trazabilidad de reportes | El sistema debe registrar cada reporte generado (estándar o asistido por IA) guardando usuario solicitante, tipo, filtros aplicados, prompt y resumen de IA (si aplica), formato, estado y fecha/hora de generación. | `PROB-04` · `USR-03`, `USR-04` |

### 3.2 Requisitos No Funcionales (`RNF-01` a `RNF-09`)

| ID | Categoría | Especificación medible | Origen |
|---|---|---|---|
| **RNF-01** | Rendimiento (Marcaciones) | El 95% (`p95`) de las solicitudes de registro de entrada/salida debe responder en `<= 500 ms` bajo picos de al menos `200 marcaciones/minuto`. | `PROB-01` · `USR-01` |
| **RNF-02** | Rendimiento (Consultas y reportes) | Listados paginados: `<= 1 s (p95)`. Reportes estándar (hasta 12 meses / 500 empleados): `<= 3 s (p95)`. Reportes con resumen IA: `<= 12 s` (o con estado consultable si exceden ese tiempo). | `PROB-04` · `USR-02`, `USR-03` |
| **RNF-03** | Seguridad (Acceso y datos) | Contraseñas almacenadas con hash seguro (ej. BCrypt), comunicación cifrada sobre `HTTPS/TLS 1.2+`, sesiones/tokens con expiración controlada y consultas parametrizadas para prevenir inyección SQL. | `PROB-01` · `USR-01..04` |
| **RNF-04** | Seguridad (Guardrails de IA) | La IA **nunca** ejecutará SQL libre ni operaciones de escritura/borrado; operará únicamente sobre consultas de solo lectura validadas y filtradas según el rol del usuario. | `PROB-04` · `USR-03`, `USR-04` |
| **RNF-05** | Integridad temporal y de datos | Todas las marcaciones deben usar la hora oficial del servidor con fecha y hora exacta (`YYYY-MM-DD HH:mm:ss`) y consistencia transaccional respaldada por restricciones de integridad relacional (PK, FK, unicidad y validación de dominios). | `PROB-01`, `PROB-02` · `USR-01`, `USR-03` |
| **RNF-06** | Disponibilidad y resiliencia | Disponibilidad objetivo `>= 99.5%` en horario laboral. Si el servicio de IA falla o supera su tiempo límite, las marcaciones, novedades y reportes estándar deben seguir funcionando con normalidad (degradación elegante). | `PROB-01`, `PROB-04` · `USR-01..03` |
| **RNF-07** | Usabilidad y accesibilidad | Un empleado autenticado debe registrar su entrada o salida en `<= 2 clics` viendo claramente la fecha y hora exacta registrada. Interfaz web responsive (`>= 360px` móvil y `>= 1280px` escritorio) cumpliendo contraste y navegación `WCAG 2.1 AA`. | `PROB-01` · `USR-01`, `USR-02` |
| **RNF-08** | Mantenibilidad | Backend organizado por capas limpias en Spring Boot (controladores, servicios, repositorios y dominio), documentación de API y pruebas automatizadas (objetivo `>= 70%`) en la lógica crítica de asistencia, festivos y novedades. | `PROB-02`, `PROB-05` · `USR-04` |
| **RNF-09** | Auditabilidad y respaldo | Toda operación crítica (ajuste de marcación, aprobación/rechazo de novedad, cambio de turno, inactivación de empleado y generación de reporte IA) debe quedar registrada con usuario, fecha/hora y detalle del cambio, junto con política de respaldos periódicos de la base de datos. | `PROB-01`, `PROB-03` · `USR-03`, `USR-04` |

### 3.3 Matriz de Trazabilidad

| Problema | Usuarios | Requisitos Funcionales | RNF Clave | Historias de Usuario | Entidades ER |
|---|---|---|---|---|---|
| **PROB-01** Registro vulnerable | `USR-01`, `USR-03`, `USR-04` | `RF-01`, `RF-08`, `RF-09`, `RF-13` | `RNF-01`, `RNF-03`, `RNF-05`, `RNF-07`, `RNF-09` | `HU-01`, `HU-06`, `HU-11` | `usuarios`, `marcaciones`, `asistencia_diaria`, `auditoria_eventos` |
| **PROB-02** Detección tardía | `USR-02`, `USR-03` | `RF-05`, `RF-06`, `RF-07`, `RF-10`, `RF-11`, `RF-12`, `RF-19` | `RNF-05`, `RNF-08` | `HU-04`, `HU-05`, `HU-07`, `HU-08`, `HU-09`, `HU-10`, `HU-15` | `turnos`, `turno_dias`, `empleado_turnos`, `dias_festivos`, `asistencia_diaria` |
| **PROB-03** Novedades dispersas | `USR-01`, `USR-02`, `USR-03` | `RF-02`, `RF-11`, `RF-13`, `RF-14`, `RF-15`, `RF-16`, `RF-17` | `RNF-03`, `RNF-09` | `HU-01`, `HU-11`, `HU-12`, `HU-13`, `HU-14` | `tipos_novedad`, `novedades`, `asistencia_diaria`, `auditoria_eventos` |
| **PROB-04** Reportes lentos | `USR-02`, `USR-03`, `USR-04` | `RF-07`, `RF-18`, `RF-19`, `RF-20`, `RF-21`, `RF-22` | `RNF-02`, `RNF-04`, `RNF-06`, `RNF-09` | `HU-15`, `HU-16` | `asistencia_diaria`, `dias_festivos`, `novedades`, `reportes_generados` |
| **PROB-05** Datos desactualizados | `USR-02`, `USR-03` | `RF-02`, `RF-03`, `RF-04`, `RF-05`, `RF-06` | `RNF-08`, `RNF-09` | `HU-01`, `HU-02`, `HU-03`, `HU-04`, `HU-05` | `departamentos`, `empleados`, `turnos`, `empleado_turnos` |

---

## 4. Backlog del Producto e Historias de Usuario

### 4.1 Product Backlog Priorizado

El siguiente **Product Backlog** consolida y prioriza las 16 historias de usuario del aplicativo web por épica, prioridad de negocio, estimación relativa en *Story Points* (`SP`) y trazabilidad hacia los requisitos funcionales:

| ID | Épica / Módulo | Historia de Usuario | Actor Principal | Prioridad | SP | Requisitos |
|---|---|---|---|---|---|---|
| **HU-01** | Acceso y Seguridad | Inicio de sesión y control de acceso por rol | Todos (`USR-01..04`) | Alta | 5 | `RF-01`, `RF-02` |
| **HU-02** | Empleados y Organización | Administrar departamentos y asignar supervisores | Admin RR.HH. (`USR-03`) | Alta | 3 | `RF-03` |
| **HU-03** | Empleados y Organización | Gestionar maestro de empleados sin pérdida de historial | Admin RR.HH. (`USR-03`) | Alta | 5 | `RF-04` |
| **HU-04** | Turnos y Festivos | Configurar plantillas de turnos y calendario de días festivos | Admin RR.HH. (`USR-03`) | Alta | 5 | `RF-05`, `RF-07` |
| **HU-05** | Turnos y Festivos | Asignar turnos a empleados conservando vigencias históricas | Admin RR.HH. (`USR-03`) | Alta | 5 | `RF-06` |
| **HU-06** | Marcaciones | Registrar entrada y salida con fecha y hora exacta del servidor | Empleado (`USR-01`) | Crítica | 8 | `RF-08`, `RF-09` |
| **HU-07** | Marcaciones | Evaluar automáticamente retardos (sin tolerancia) y duración de jornada | Supervisor / RR.HH. | Crítica | 5 | `RF-10` |
| **HU-08** | Marcaciones | Detección automática diaria de ausencias respetando días festivos | Admin RR.HH. (`USR-03`) | Alta | 5 | `RF-07`, `RF-11` |
| **HU-09** | Marcaciones | Consultar historial personal de asistencia con fecha y hora exacta | Empleado (`USR-01`) | Media | 3 | `RF-12` |
| **HU-10** | Marcaciones | Monitorear el tablero diario de asistencia del equipo | Supervisor / RR.HH. | Alta | 5 | `RF-12`, `RF-02` |
| **HU-11** | Marcaciones | Registrar ajustes auditados de marcaciones | Admin RR.HH. (`USR-03`) | Alta | 5 | `RF-13` |
| **HU-12** | Novedades | Administrar catálogo de tipos de novedad | Admin RR.HH. (`USR-03`) | Media | 3 | `RF-14` |
| **HU-13** | Novedades | Radicar y cancelar solicitudes de novedades | Empleado (`USR-01`) | Alta | 5 | `RF-15`, `RF-16` |
| **HU-14** | Novedades | Aprobar o rechazar novedades con sincronización automática | Supervisor / RR.HH. | Crítica | 8 | `RF-16`, `RF-17` |
| **HU-15** | Reportes | Consultar reportes operativos con KPIs y exportar a CSV/PDF | Supervisor / RR.HH. | Alta | 8 | `RF-18`, `RF-19`, `RF-20` |
| **HU-16** | Reportes e IA | Generar reportes y resúmenes ejecutivos asistidos por IA | Supervisor / RR.HH. | Alta | 8 | `RF-21`, `RF-22` |

### 4.2 Detalle de Historias de Usuario (HU-01 a HU-16)

Cada historia de usuario se presenta en formato de ficha estructurada indicando explícitamente **quién es el actor**, **qué quiere hacer**, **para qué lo quiere (valor de negocio)** y **bajo qué criterios verificables de aceptación** se considera completada.

### Épica 0 — Acceso y Seguridad

#### HU-01 — Inicio de sesión y control de acceso por rol

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Acceso y Seguridad · **Prioridad:** Alta · **Trazabilidad:** `RF-01`, `RF-02`, `RNF-03` |
| **¿Quién es? (Como)** | Usuario registrado del sistema (`USR-01` Empleado, `USR-02` Supervisor, `USR-03` Admin RR.HH. o `USR-04` Admin TI). |
| **¿Qué quiere? (Quiero)** | Iniciar sesión con mi correo corporativo y contraseña validada de forma segura. |
| **¿Para qué lo quiere? (Para)** | Acceder únicamente a las pantallas, acciones y registros autorizados para mi rol sin exponer datos laborales de terceros. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un usuario activo con credenciales válidas, *cuando* envía el formulario de acceso, *entonces* se inicia sesión autenticada, se registra `ultimo_acceso` y se redirige a la vista inicial de su rol.<br/>**2.** *Dado* un usuario que ingresa contraseña incorrecta 5 veces consecutivas, *cuando* realiza un sexto intento antes de 15 minutos, *entonces* el sistema bloquea temporalmente la cuenta con un mensaje seguro.<br/>**3.** *Dado* un usuario con rol `EMPLEADO`, *cuando* intenta consultar o modificar datos de otro colaborador o módulos de `ADMIN_RRHH`, *entonces* el sistema deniega la operación (`403 Forbidden`). |

---

### Épica 1 — Empleados, Departamentos, Turnos y Días Festivos

#### HU-02 — Administrar departamentos y asignar supervisores

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Empleados y Organización · **Prioridad:** Alta · **Trazabilidad:** `RF-03` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Crear, consultar, editar e inactivar departamentos, pudiendo designar un empleado activo como supervisor responsable. |
| **¿Para qué lo quiere? (Para)** | Mantener actualizada la estructura organizacional y delimitar automáticamente qué equipo supervisa cada jefe de área. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un código y nombre de departamento no repetidos, *cuando* RR.HH. guarda el formulario, *entonces* el departamento se crea en estado activo.<br/>**2.** *Dado* un departamento existente y un empleado activo asignado como `supervisor_id`, *cuando* se confirma el cambio, *entonces* dicho supervisor obtiene visibilidad del tablero diario y bandeja de novedades de ese departamento.<br/>**3.** *Dado* un departamento con empleados activos vinculados, *cuando* RR.HH. intenta inactivarlo, *entonces* el sistema impide la inactivación solicitando reasignar primero a los empleados. |

#### HU-03 — Gestionar maestro de empleados sin pérdida de historial

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Empleados y Organización · **Prioridad:** Alta · **Trazabilidad:** `RF-04`, `RNF-09` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Registrar, buscar (por nombre, documento, código o área), editar e inactivar lógicamente a los empleados de la organización. |
| **¿Para qué lo quiere? (Para)** | Mantener un censo único y actualizado del personal sujeto a control horario sin perder el historial de asistencia de empleados retirados. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un empleado nuevo con documento de identidad, código interno y correo únicos en un departamento activo, *cuando* se guarda, *entonces* queda en estado `ACTIVO` con su cuenta de usuario vinculada.<br/>**2.** *Dado* un documento, código o correo ya registrado, *cuando* se intenta duplicar, *entonces* el sistema rechaza la operación indicando el campo en conflicto.<br/>**3.** *Dado* un empleado con historial de marcaciones, *cuando* RR.HH. lo inactiva registrando `fecha_retiro`, *entonces* se bloquea su acceso y nuevas marcaciones pero se conserva íntegro todo su historial en reportes. |

#### HU-04 — Configurar plantillas de turnos y calendario de días festivos

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Empleados, Turnos y Festivos · **Prioridad:** Alta · **Trazabilidad:** `RF-05`, `RF-07` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Crear y administrar plantillas de turno (hora de entrada, hora de salida y días laborables, sin tiempo de tolerancia) y registrar fechas en el calendario de días festivos. |
| **¿Para qué lo quiere? (Para)** | Establecer reglas claras y reutilizables de puntualidad y evitar que el sistema marque ausencias en días festivos oficiales. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un turno con nombre único, hora de entrada, hora de salida y al menos un día laborable (1 a 7), *cuando* se guarda, *entonces* queda disponible para asignación sin campo de tolerancia.<br/>**2.** *Dado* una fecha festiva no registrada (ej. `2026-12-08`), *cuando* RR.HH. la agrega en `dias_festivos`, *entonces* queda marcada como fecha no laborable para el cierre diario de ausencias y reportes.<br/>**3.** *Dado* una fecha ya existente en `dias_festivos`, *cuando* se intenta registrar nuevamente, *entonces* el sistema impide el duplicado. |

#### HU-05 — Asignar turnos a empleados conservando vigencias históricas

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Empleados, Turnos y Festivos · **Prioridad:** Alta · **Trazabilidad:** `RF-06`, `RNF-09` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Asignar o cambiar el turno de un empleado indicando la fecha exacta desde la cual entra en vigencia. |
| **¿Para qué lo quiere? (Para)** | Reflejar rotaciones o cambios de horario sin corromper los cálculos de asistencia de fechas anteriores. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un empleado con turno vigente abierto (`fecha_fin = NULL`), *cuando* se le asigna un nuevo turno a partir del `2026-04-01`, *entonces* el turno previo se cierra automáticamente en `2026-03-31` y el nuevo queda activo.<br/>**2.** *Dado* un intento de asignar una vigencia cuyas fechas se solapan con otra asignación del mismo empleado, *cuando* se intenta persistir, *entonces* el sistema rechaza la operación. |

---

### Épica 2 — Marcaciones y Control Diario de Asistencia

#### HU-06 — Registrar entrada y salida con fecha y hora exacta del servidor

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Crítica · **Trazabilidad:** `RF-08`, `RF-09`, `RNF-01`, `RNF-05`, `RNF-07` |
| **¿Quién es? (Como)** | Empleado activo (`USR-01`). |
| **¿Qué quiere? (Quiero)** | Registrar únicamente mi entrada al iniciar la jornada y mi salida al finalizarla en máximo dos clics, visualizando la fecha y hora exacta oficial registrada. |
| **¿Para qué lo quiere? (Para)** | Dejar constancia rápida, transparente y verificable de mi jornada laboral diaria sin depender de planillas físicas. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un empleado activo con turno vigente y sin `ENTRADA` hoy, *cuando* presiona "Registrar Entrada", *entonces* el servidor guarda el registro con su **fecha y hora exacta oficial** (`YYYY-MM-DD HH:mm:ss`), origen e IP, y muestra un comprobante visible con esa fecha y hora.<br/>**2.** *Dado* un empleado con `ENTRADA` ya registrada hoy, *cuando* presiona "Registrar Salida", *entonces* el sistema guarda la `SALIDA` con fecha y hora exacta oficial y la muestra en pantalla.<br/>**3.** *Dado* un empleado sin `ENTRADA` previa en la jornada, *cuando* intenta marcar `SALIDA`, *entonces* el sistema bloquea la acción por secuencia inválida.<br/>**4.** *Dado* un doble clic accidental dentro de los 60 segundos posteriores a una marcación, *cuando* se envía la segunda petición, *entonces* el sistema rechaza el duplicado sin insertar un nuevo registro. |

#### HU-07 — Evaluar automáticamente retardos (sin tolerancia) y duración de jornada

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Crítica · **Trazabilidad:** `RF-10`, `RNF-05` |
| **¿Quién es? (Como)** | Supervisor de Área (`USR-02`) o Administrador de RR.HH. (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Que el sistema clasifique automáticamente cada entrada frente a la hora oficial del turno (sin tiempo de tolerancia) y calcule el tiempo trabajado al registrar la salida. |
| **¿Para qué lo quiere? (Para)** | Eliminar cálculos manuales en hojas de cálculo y contar con indicadores objetivos de puntualidad al instante. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un turno `08:00–17:00` sin tolerancia, *cuando* el empleado marca `ENTRADA` a las `07:58:24` o `08:00:00`, *entonces* la jornada queda en `PRESENTE`, guarda la fecha/hora exacta y `minutos_retardo = 0`.<br/>**2.** *Dado* el mismo turno, *cuando* marca `ENTRADA` a las `08:18:20`, *entonces* la jornada queda en `RETARDO` mostrando `YYYY-MM-DD 08:18:20` y `minutos_retardo = 18` contados directamente desde las `08:00`.<br/>**3.** *Dado* una jornada con `ENTRADA` y `SALIDA` registradas, *cuando* se procesa la salida, *entonces* se calcula automáticamente `minutos_trabajados` entre ambas marcas exactas. |

#### HU-08 — Detección automática diaria de ausencias respetando días festivos

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Alta · **Trazabilidad:** `RF-07`, `RF-11` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Que al cierre diario el sistema identifique automáticamente a los empleados activos que no marcaron entrada, excluyendo días festivos y días no laborables. |
| **¿Para qué lo quiere? (Para)** | Distinguir de forma automática e inmediata las ausencias injustificadas de las jornadas justificadas por novedad sin generar falsas ausencias en festivos. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un día laboral no festivo donde un empleado activo no registró `ENTRADA` ni tiene novedad aprobada, *cuando* corre el cierre diario, *entonces* su jornada se marca como `AUSENTE`.<br/>**2.** *Dado* un día laboral no festivo sin marcación pero cubierto por una novedad `APROBADA` que justifica ausencia, *cuando* corre el cierre diario, *entonces* se registra como `JUSTIFICADO` vinculada a `novedad_id`.<br/>**3.** *Dado* una fecha activa en `dias_festivos` o un día no laborable del turno, *cuando* corre el cierre diario, *entonces* no se genera ausencia. |

#### HU-09 — Consultar historial personal de asistencia con fecha y hora exacta

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Media · **Trazabilidad:** `RF-12` |
| **¿Quién es? (Como)** | Empleado (`USR-01`). |
| **¿Qué quiere? (Quiero)** | Consultar mi historial de jornadas filtrado por rango de fechas viendo la fecha y hora exacta de cada entrada y salida, mis retardos y novedades. |
| **¿Para qué lo quiere? (Para)** | Hacer seguimiento a mi puntualidad y verificar oportunamente si requiero radicar una novedad o reportar un olvido. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un empleado autenticado que selecciona un rango de fechas, *cuando* consulta su historial, *entonces* visualiza únicamente sus registros ordenados por fecha con fecha/hora exacta de entrada, fecha/hora exacta de salida, estado y novedad vinculada.<br/>**2.** *Dado* un intento del empleado por consultar el historial de otro colaborador, *cuando* envía la solicitud, *entonces* el sistema responde `403 Forbidden`. |

#### HU-10 — Monitorear el tablero diario de asistencia del equipo

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Alta · **Trazabilidad:** `RF-12`, `RF-02` |
| **¿Quién es? (Como)** | Supervisor de Área (`USR-02`) o Administrador de RR.HH. (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Visualizar un tablero diario con contadores resumidos y el detalle en tiempo real (con fecha y hora exacta de entrada y salida) del personal bajo mi alcance. |
| **¿Para qué lo quiere? (Para)** | Identificar el mismo día quién llegó tarde, quién está ausente y quién tiene novedad aprobada, permitiendo tomar decisiones operativas a tiempo. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un `SUPERVISOR` autenticado, *cuando* abre el tablero diario, *entonces* visualiza los contadores (Presentes, Retardos, Ausentes, Justificados) y la tabla con fecha/hora exacta únicamente de su(s) departamento(s).<br/>**2.** *Dado* un `ADMIN_RRHH`, *cuando* abre el tablero, *entonces* visualiza el consolidado global con filtro por departamento y por estado. |

#### HU-11 — Registrar ajustes auditados de marcaciones

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Marcaciones · **Prioridad:** Alta · **Trazabilidad:** `RF-13`, `RNF-09` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Registrar una marcación manual o correctiva (entrada o salida con fecha y hora exacta y motivo obligatorio) sin borrar ni sobrescribir el registro original. |
| **¿Para qué lo quiere? (Para)** | Subsanar olvidos comprobados o fallas de conectividad preservando la trazabilidad completa ante auditorías. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un ajuste con tipo (`ENTRADA` o `SALIDA`), fecha/hora exacta y motivo de al menos 10 caracteres, *cuando* RR.HH. lo guarda, *entonces* se crea la marcación con `es_ajuste = true`, se conserva la marca previa (si existía), se recalcula `asistencia_diaria` y se registra en `auditoria_eventos`.<br/>**2.** *Dado* un intento de ajuste sin motivo válido o por un usuario sin rol `ADMIN_RRHH`, *cuando* se envía, *entonces* el sistema rechaza la operación. |

---

### Épica 3 — Módulo de Novedades

#### HU-12 — Administrar catálogo de tipos de novedad

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Novedades · **Prioridad:** Media · **Trazabilidad:** `RF-14` |
| **¿Quién es? (Como)** | Administrador de Recursos Humanos (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Crear, editar e inactivar tipos de novedad definiendo sus reglas (si justifica ausencia, si es remunerada, si exige soporte y si requiere aprobación). |
| **¿Para qué lo quiere? (Para)** | Estandarizar las solicitudes del personal según el reglamento interno y parametrizar cómo impactan en la asistencia. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un tipo de novedad nuevo (ej. `INCAPACIDAD_MEDICA` con `justifica_ausencia = true` y `requiere_soporte = true`), *cuando* se crea, *entonces* aparece disponible en el formulario de solicitudes.<br/>**2.** *Dado* un tipo de novedad con solicitudes pasadas, *cuando* RR.HH. lo inactiva, *entonces* deja de ofrecerse en nuevas solicitudes sin afectar el historial previo. |

#### HU-13 — Radicar y cancelar solicitudes de novedades

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Novedades · **Prioridad:** Alta · **Trazabilidad:** `RF-15`, `RF-16` |
| **¿Quién es? (Como)** | Empleado activo (`USR-01`). |
| **¿Qué quiere? (Quiero)** | Radicar solicitudes de incapacidad, permiso, vacaciones o corrección adjuntando soporte cuando aplique, y poder cancelarlas mientras sigan pendientes. |
| **¿Para qué lo quiere? (Para)** | Formalizar mis novedades en un solo canal trazable sin depender de correos o mensajes informales y conocer su estado en todo momento. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un tipo de novedad que exige soporte, *cuando* se intenta enviar sin soporte, *entonces* el sistema bloquea el envío indicando el requisito obligatorio.<br/>**2.** *Dado* una solicitud válida cuyas fechas no se solapan con otra novedad `PENDIENTE` o `APROBADA` del empleado, *cuando* se radica, *entonces* queda en estado `PENDIENTE` en la bandeja del supervisor.<br/>**3.** *Dado* una solicitud en estado `PENDIENTE`, *cuando* el empleado elige cancelarla, *entonces* pasa a `CANCELADA`; si ya fue aprobada o rechazada, la cancelación queda bloqueada. |

#### HU-14 — Aprobar o rechazar novedades con sincronización automática

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Novedades · **Prioridad:** Crítica · **Trazabilidad:** `RF-16`, `RF-17`, `RNF-09` |
| **¿Quién es? (Como)** | Supervisor de Área (`USR-02`) o Administrador de RR.HH. (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Revisar las novedades pendientes de mi equipo y aprobarlas o rechazarlas registrando observaciones, actualizando automáticamente las jornadas afectadas al aprobar. |
| **¿Para qué lo quiere? (Para)** | Mantener coherencia exacta entre los permisos aprobados y los reportes diarios/mensuales de asistencia sin editar registros manualmente. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* una novedad `PENDIENTE` que justifica ausencia entre `fecha_inicio` y `fecha_fin`, *cuando* el supervisor o RR.HH. la aprueba, *entonces* pasa a `APROBADA` guardando aprobador y fecha/hora de resolución, y todas las jornadas laborables no festivas de ese rango se actualizan a `JUSTIFICADO` vinculadas a la novedad.<br/>**2.** *Dado* una novedad `PENDIENTE`, *cuando* el revisor intenta rechazarla sin escribir comentario, *entonces* el sistema exige `comentario_resolucion` obligatorio.<br/>**3.** *Dado* un supervisor intentando resolver una novedad de un departamento que no supervisa, *cuando* envía la acción, *entonces* el sistema responde `403 Forbidden`. |

---

### Épica 4 — Módulo de Reportes e Inteligencia Artificial

#### HU-15 — Consultar reportes operativos con KPIs y exportar a CSV/PDF

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Reportes · **Prioridad:** Alta · **Trazabilidad:** `RF-18`, `RF-19`, `RF-20`, `RF-22`, `RNF-02` |
| **¿Quién es? (Como)** | Supervisor de Área (`USR-02`) o Administrador de RR.HH. (`USR-03`). |
| **¿Qué quiere? (Quiero)** | Generar reportes de asistencia (con fecha y hora exacta de entrada y salida), retardos, ausencias y novedades filtrables por periodo, área, empleado o estado, visualizar sus KPIs y exportarlos a CSV y PDF. |
| **¿Para qué lo quiere? (Para)** | Agilizar los cierres quincenales/mensuales y entregar respaldos verificables a gerencia y al área encargada de nómina. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* un rango de fechas y filtros opcionales, *cuando* se consulta el reporte, *entonces* se muestran los KPIs consolidados (excluyendo festivos) y la tabla paginada respetando el alcance del rol.<br/>**2.** *Dado* un reporte filtrado, *cuando* se hace clic en Exportar CSV o PDF, *entonces* se descarga el archivo con los mismos filtros aplicados, fecha/hora exacta de marcaciones, fecha de emisión y usuario generador, registrando la emisión en `reportes_generados`. |

#### HU-16 — Generar reportes y resúmenes ejecutivos asistidos por IA

| Elemento | Especificación |
|---|---|
| **Metadatos** | **Módulo:** Reportes e IA · **Prioridad:** Alta · **Trazabilidad:** `RF-21`, `RF-22`, `RNF-04`, `RNF-06` |
| **¿Quién es? (Como)** | Administrador de RR.HH. (`USR-03`) o Supervisor de Área (`USR-02`). |
| **¿Qué quiere? (Quiero)** | Formular consultas de asistencia en lenguaje natural y recibir junto a las cifras reales un resumen ejecutivo redactado por IA con hallazgos y tendencias. |
| **¿Para qué lo quiere? (Para)** | Detectar rápidamente patrones de retardos o ausentismo por área y preparar análisis gerenciales en segundos sin construir tablas dinámicas manuales. |
| **¿Bajo qué criterios? (Criterios de aceptación)** | **1.** *Dado* una petición válida en lenguaje natural, *cuando* se ejecuta el asistente IA, *entonces* se traduce a filtros estructurados de solo lectura respetando el rol del usuario, se consultan las cifras reales y se muestran tanto la tabla/KPIs verificables como el resumen ejecutivo en español.<br/>**2.** *Dado* un prompt que intente alterar datos o acceder a departamentos fuera del rol, *cuando* se procesa, *entonces* la capa de guardrails rechaza la acción sin ejecutar SQL libre.<br/>**3.** *Dado* una indisponibilidad o timeout del servicio de IA, *cuando* se solicita un reporte, *entonces* los datos tabulares y KPIs reales siguen disponibles junto con un aviso claro de degradación elegante. |

---

## 5. Modelo de Datos Conceptual y Lógico (Modelo Entidad-Relación)

> Esta sección especifica el modelo Entidad-Relación a nivel conceptual y lógico en **Tercera Forma Normal (3FN)** con 13 entidades, detallando atributos, claves primarias, claves foráneas, cardinalidades y reglas de integridad previas a la implementación física de la base de datos.

### 5.1 Diagrama Entidad-Relación (3FN)

![Modelo Entidad-Relación Conceptual y Lógico](diagramas/01-modelo-er-conceptual-logico.png)

### 5.2 Diccionario de entidades, claves y reglas

1. **`usuarios`** — Credenciales de acceso y rol. **PK:** `id`. **UK:** `email`. **Reglas:** `rol` en (`EMPLEADO`, `SUPERVISOR`, `ADMIN_RRHH`, `ADMIN_SISTEMA`); `intentos_fallidos >= 0`.
2. **`departamentos`** — Áreas organizacionales. **PK:** `id`. **UK:** `codigo`, `nombre`. **FK:** `supervisor_id -> empleados(id)` *(opcional)*.
3. **`empleados`** — Maestro de personal. **PK:** `id`. **UK:** `usuario_id` *(opcional)*, `codigo_empleado`, `documento_identidad`. **FK:** `usuario_id -> usuarios(id)`, `departamento_id -> departamentos(id)`. **Reglas:** `estado` en (`ACTIVO`, `INACTIVO`, `SUSPENDIDO`); `fecha_retiro >= fecha_ingreso` si existe.
4. **`turnos`** — Plantillas de horario (sin tiempo de tolerancia). **PK:** `id`. **UK:** `nombre`. **Atributos clave:** `nombre`, `hora_entrada`, `hora_salida`, `activo`.
5. **`turno_dias`** — Días laborables del turno en 1FN. **PK:** `(turno_id, dia_semana)`. **FK:** `turno_id -> turnos(id)`. **Reglas:** `dia_semana` entre `1` (Lunes) y `7` (Domingo).
6. **`empleado_turnos`** — Historial de asignación de turnos (resuelve N:M). **PK:** `id`. **FK:** `empleado_id -> empleados(id)`, `turno_id -> turnos(id)`, `asignado_por -> usuarios(id)`. **Reglas:** `fecha_fin` nula (vigente) o `>= fecha_inicio`; sin vigencias solapadas para el mismo empleado.
7. **`dias_festivos`** — Calendario de fechas no laborables. **PK:** `id`. **UK:** `fecha`. **Reglas:** Excluye fechas activas del cierre automático de ausencias (`RF-11`), del sincronizado de novedades (`RF-17`) y del denominador de días laborables en reportes (`RF-19`).
8. **`asistencia_diaria`** — Consolidado diario por empleado y fecha. **PK:** `id`. **UK:** `(empleado_id, fecha)`. **FK:** `empleado_id -> empleados(id)`, `turno_id -> turnos(id)`, `novedad_id -> novedades(id)` *(opcional)*. **Atributos clave:** `fecha_hora_entrada` y `fecha_hora_salida` exactas, `minutos_retardo`, `minutos_trabajados`, `estado` (`PRESENTE`, `RETARDO`, `AUSENTE`, `JUSTIFICADO`, `INCOMPLETO`, `SALIDA_ANTICIPADA`).
9. **`marcaciones`** — Bitácora inmutable de entradas, salidas y ajustes. **PK:** `id`. **FK:** `asistencia_diaria_id -> asistencia_diaria(id)`, `marcacion_corregida_id -> marcaciones(id)` *(autorreferencia opcional)*, `registrado_por -> usuarios(id)`. **Reglas:** `tipo` únicamente `ENTRADA` o `SALIDA`; `fecha_hora_registro` oficial del servidor; `motivo_ajuste` obligatorio si `es_ajuste = true`.
10. **`tipos_novedad`** — Catálogo de novedades. **PK:** `id`. **UK:** `codigo`, `nombre`. Define `justifica_ausencia`, `es_remunerada`, `requiere_soporte` y `requiere_aprobacion`.
11. **`novedades`** — Solicitudes de permisos, incapacidades, vacaciones o correcciones. **PK:** `id`. **FK:** `empleado_id -> empleados(id)`, `tipo_novedad_id -> tipos_novedad(id)`, `aprobador_id -> usuarios(id)` *(opcional)*. **Reglas:** `fecha_fin >= fecha_inicio`; `estado` en (`PENDIENTE`, `APROBADA`, `RECHAZADA`, `CANCELADA`); `comentario_resolucion` obligatorio si `RECHAZADA`.
12. **`reportes_generados`** — Historial de reportes estándar e IA. **PK:** `id`. **FK:** `solicitado_por -> usuarios(id)`, `departamento_id -> departamentos(id)` *(opcional)*.
13. **`auditoria_eventos`** — Bitácora de acciones críticas (`RNF-09`). **PK:** `id`. **FK:** `usuario_id -> usuarios(id)` *(opcional para procesos automáticos)*.

### 5.3 Resumen de cardinalidades

| Relación | Cardinalidad | Significado |
|---|---|---|
| `usuarios` -> `empleados` | `1 : 0..1` | Un usuario puede corresponder a un empleado; un empleado tiene a lo sumo una cuenta. |
| `departamentos` -> `empleados` | `1 : 0..N` | Un departamento agrupa cero o muchos empleados; cada empleado pertenece a un departamento. |
| `empleados` -> `departamentos` *(supervisa)* | `0..1 : 0..N` | Un departamento tiene cero o un supervisor; un supervisor puede dirigir uno o varios departamentos. |
| `turnos` -> `turno_dias` | `1 : 1..7` | Todo turno tiene entre 1 y 7 días laborables definidos. |
| `empleados` <-> `turnos` *(vía `empleado_turnos`)* | `N : M` | Historial temporal de turnos por empleado sin solapamientos. |
| `empleados` -> `asistencia_diaria` | `1 : 0..N` | Máximo una jornada consolidada por empleado y fecha. |
| `asistencia_diaria` -> `marcaciones` | `1 : 0..N` | Cero marcaciones (ausente/justificado) o eventos de `ENTRADA`, `SALIDA` y ajustes. |
| `marcaciones` -> `marcaciones` *(corrige_a)* | `0..1 : 0..N` | Un ajuste manual referencia la marcación previa sin eliminarla. |
| `novedades` -> `asistencia_diaria` | `0..1 : 0..N` | Una novedad aprobada de varios días justifica múltiples jornadas diarias. |
| `empleados` -> `novedades` | `1 : 0..N` | Un empleado puede radicar múltiples solicitudes. |
| `tipos_novedad` -> `novedades` | `1 : 0..N` | Cada novedad pertenece a un único tipo del catálogo. |
| `usuarios` -> `novedades` *(resuelve)* | `0..1 : 0..N` | Una novedad pendiente no tiene aprobador; al resolverse se vincula al revisor. |

### 5.4 Justificación de decisiones de diseño no evidentes

1. **Separar `asistencia_diaria` de `marcaciones`:** Una ausencia es la *falta* de marcaciones; `asistencia_diaria` registra explícitamente ausencias, guarda `fecha_hora_entrada` y `fecha_hora_salida` exactas, congela el `turno_id` del día y vincula la `novedad_id` aprobada.
2. **Incluir `dias_festivos` como entidad independiente de calendario:** Evita falsas ausencias en festivos sin crear permisos manuales por cada empleado.
3. **3FN estricta en `marcaciones` y `turno_dias`:** `marcaciones` no duplica `empleado_id` (evitando contradicciones con `asistencia_diaria`), y `turno_dias` evita listas de días concatenadas en un solo campo.
4. **Referencia circular segura (`departamentos.supervisor_id` opcional):** Permite crear el departamento primero, registrar empleados y luego designar al supervisor sin bloqueos de integridad.
5. **Desacoplar `usuarios` de `empleados` (`1 : 0..1`):** Permite cuentas puramente administrativas (`ADMIN_SISTEMA`) sin incluirlas en reportes de asistencia.
6. **Inmutabilidad en `marcaciones`:** Los ajustes nunca destruyen el registro original; se enlazan con `es_ajuste = true`, `marcacion_corregida_id` y `motivo_ajuste`.

---

## 6. Diagramas UML del Sistema

A continuación se presentan los diagramas estructurales, funcionales, de comportamiento y de arquitectura lógica que respaldan el diseño del aplicativo web.

### 6.1 Diagrama de Casos de Uso

![Diagrama de Casos de Uso UML](diagramas/02-uml-casos-de-uso.png)

### 6.2 Diagrama de Clases de Dominio

![Diagrama de Clases de Dominio UML](diagramas/03-uml-clases-dominio.png)

### 6.3 Diagrama de Secuencia — Registro de Entrada y Salida

![Diagrama de Secuencia — Marcación Entrada y Salida](diagramas/04-uml-secuencia-marcacion.png)

### 6.4 Diagrama de Secuencia — Reporte Asistido por IA

![Diagrama de Secuencia — Reporte Asistido por IA](diagramas/05-uml-secuencia-reportes-ia.png)

### 6.5 Diagramas de Estados — Novedad y Asistencia Diaria

![Diagramas de Estados UML — Novedad y Asistencia Diaria](diagramas/06-uml-estados-novedad-asistencia.png)

### 6.6 Diagrama de Componentes / Arquitectura Lógica

![Diagrama de Arquitectura Lógica y Componentes UML](diagramas/07-uml-arquitectura-logica.png)

---

## 7. Prototipos Visuales de Referencia (Mockups)

Los siguientes prototipos visuales ilustran las pantallas principales del aplicativo web para los distintos perfiles de usuario:

- **Pantalla 1 — Inicio de Sesión Corporativo:** ![Inicio de Sesión](mockups/01-inicio-sesion.png)
- **Pantalla 2 — Panel Diario de Asistencia (RR.HH. / Supervisor):** ![Panel Diario](mockups/02-panel-diario.png)
- **Pantalla 3 — Portal del Empleado (Mi Marcación Entrada y Salida):** ![Mi Marcación](mockups/03-mi-marcacion.png)
- **Pantalla 4 — Empleados, Departamentos, Turnos y Días Festivos:** ![Empleados y Turnos](mockups/04-empleados-turnos-festivos.png)
- **Pantalla 5 — Gestión de Novedades y Permisos:** ![Novedades](mockups/05-novedades-permisos.png)
- **Pantalla 6 — Reportes de Asistencia y Asistente de IA:** ![Reportes e IA](mockups/06-reportes-ia.png)

---

## 8. Decisiones Operativas y Técnicas Confirmadas

Se dejan formalmente definidas las siguientes decisiones operativas y técnicas como línea base para la fase de implementación:

| # | Aspecto | Decisión confirmada |
|---|---|---|
| **1** | **Jornadas sin marcación de salida** | Si un empleado registra `ENTRADA` y no registra `SALIDA` al finalizar el día, la jornada queda en estado `INCOMPLETO` para regularización mediante ajuste auditado por `ADMIN_RRHH` (`RF-13`). |
| **2** | **Horas extra** | No se calculan horas extra en el MVP; el sistema registra y reporta la fecha y hora exacta de entrada y salida junto con la duración total de la jornada (`minutos_trabajados`). |
| **3** | **Turnos y hora de corte diario** | En el MVP se manejan únicamente turnos diurnos dentro del mismo día calendario, ejecutando el cierre automático diario de ausencias a las `23:59` (excluyendo `dias_festivos`). |
| **4** | **Servicio de IA y privacidad** | El asistente de reportes operará con un **modelo local (ej. Ollama) sin salida a internet**, garantizando privacidad total de los datos laborales y manteniendo ejecución de solo lectura con degradación elegante (`RNF-04`, `RNF-06`). |
| **5** | **Almacenamiento de soportes** | Los soportes adjuntos de novedades (incapacidades, permisos) se almacenarán en el servidor local aceptando formatos `PDF`, `JPG` y `PNG` con un tamaño máximo de `5 MB` por archivo. |
