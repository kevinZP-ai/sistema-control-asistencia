-- ============================================================================
-- V1__init_schema.sql
-- Esquema físico completo (13 entidades en 3FN) - Sistema de Control de Asistencia
-- Motor: PostgreSQL 18 | Extensión: btree_gist
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;

-- 1. USUARIOS
CREATE TABLE usuarios (
    id                BIGSERIAL PRIMARY KEY,
    email             VARCHAR(150) NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    rol               VARCHAR(30)  NOT NULL,
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos INTEGER      NOT NULL DEFAULT 0,
    bloqueado_hasta   TIMESTAMPTZ  NULL,
    ultimo_acceso     TIMESTAMPTZ  NULL,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('EMPLEADO', 'SUPERVISOR', 'ADMIN_RRHH', 'ADMIN_SISTEMA')),
    CONSTRAINT ck_usuarios_intentos CHECK (intentos_fallidos >= 0)
);

-- 2. DEPARTAMENTOS (FK supervisor_id se enlaza después de crear empleados)
CREATE TABLE departamentos (
    id            BIGSERIAL PRIMARY KEY,
    codigo        VARCHAR(30)  NOT NULL UNIQUE,
    nombre        VARCHAR(120) NOT NULL UNIQUE,
    descripcion   TEXT         NULL,
    supervisor_id BIGINT       NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 3. EMPLEADOS
CREATE TABLE empleados (
    id                  BIGSERIAL PRIMARY KEY,
    usuario_id          BIGINT       NULL UNIQUE,
    departamento_id     BIGINT       NOT NULL,
    codigo_empleado     VARCHAR(40)  NOT NULL UNIQUE,
    documento_identidad VARCHAR(40)  NOT NULL UNIQUE,
    nombres             VARCHAR(100) NOT NULL,
    apellidos           VARCHAR(100) NOT NULL,
    cargo               VARCHAR(120) NOT NULL,
    telefono            VARCHAR(30)  NULL,
    fecha_ingreso       DATE         NOT NULL,
    fecha_retiro        DATE         NULL,
    estado              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT fk_empleados_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_empleados_departamento FOREIGN KEY (departamento_id) REFERENCES departamentos (id),
    CONSTRAINT ck_empleados_estado CHECK (estado IN ('ACTIVO', 'INACTIVO', 'SUSPENDIDO')),
    CONSTRAINT ck_empleados_fechas CHECK (fecha_retiro IS NULL OR fecha_retiro >= fecha_ingreso)
);

-- Referencia circular segura departamentos.supervisor_id -> empleados(id)
ALTER TABLE departamentos
    ADD CONSTRAINT fk_departamentos_supervisor
    FOREIGN KEY (supervisor_id) REFERENCES empleados (id);

-- 4. TURNOS (sin tiempo de tolerancia; turnos diurnos en el MVP)
CREATE TABLE turnos (
    id           BIGSERIAL PRIMARY KEY,
    nombre       VARCHAR(100) NOT NULL UNIQUE,
    hora_entrada TIME         NOT NULL,
    hora_salida  TIME         NOT NULL,
    activo       BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_turnos_horario_diurno CHECK (hora_salida > hora_entrada)
);

-- 5. TURNO_DIAS (1FN: 1=Lunes .. 7=Domingo)
CREATE TABLE turno_dias (
    turno_id   BIGINT   NOT NULL,
    dia_semana SMALLINT NOT NULL,
    PRIMARY KEY (turno_id, dia_semana),
    CONSTRAINT fk_turno_dias_turno FOREIGN KEY (turno_id) REFERENCES turnos (id) ON DELETE CASCADE,
    CONSTRAINT ck_turno_dias_semana CHECK (dia_semana BETWEEN 1 AND 7)
);

-- 6. EMPLEADO_TURNOS (historial de vigencias sin solapamientos)
CREATE TABLE empleado_turnos (
    id           BIGSERIAL PRIMARY KEY,
    empleado_id  BIGINT      NOT NULL,
    turno_id     BIGINT      NOT NULL,
    fecha_inicio DATE        NOT NULL,
    fecha_fin    DATE        NULL,
    asignado_por BIGINT      NOT NULL,
    creado_en    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_empleado_turnos_empleado FOREIGN KEY (empleado_id) REFERENCES empleados (id),
    CONSTRAINT fk_empleado_turnos_turno FOREIGN KEY (turno_id) REFERENCES turnos (id),
    CONSTRAINT fk_empleado_turnos_usuario FOREIGN KEY (asignado_por) REFERENCES usuarios (id),
    CONSTRAINT ck_empleado_turnos_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio),
    CONSTRAINT ex_empleado_turnos_no_solapamiento EXCLUDE USING gist (
        empleado_id WITH =,
        daterange(fecha_inicio, fecha_fin, '[]') WITH &&
    )
);

-- 7. DIAS_FESTIVOS
CREATE TABLE dias_festivos (
    id          BIGSERIAL PRIMARY KEY,
    fecha       DATE         NOT NULL UNIQUE,
    nombre      VARCHAR(120) NOT NULL,
    descripcion TEXT         NULL,
    activo      BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 8. TIPOS_NOVEDAD
CREATE TABLE tipos_novedad (
    id                  BIGSERIAL PRIMARY KEY,
    codigo              VARCHAR(40)  NOT NULL UNIQUE,
    nombre              VARCHAR(120) NOT NULL UNIQUE,
    descripcion         TEXT         NULL,
    justifica_ausencia  BOOLEAN      NOT NULL DEFAULT TRUE,
    es_remunerada       BOOLEAN      NOT NULL DEFAULT TRUE,
    requiere_soporte    BOOLEAN      NOT NULL DEFAULT FALSE,
    requiere_aprobacion BOOLEAN      NOT NULL DEFAULT TRUE,
    activo              BOOLEAN      NOT NULL DEFAULT TRUE
);

-- 9. NOVEDADES
CREATE TABLE novedades (
    id                    BIGSERIAL PRIMARY KEY,
    empleado_id           BIGINT       NOT NULL,
    tipo_novedad_id       BIGINT       NOT NULL,
    fecha_inicio          DATE         NOT NULL,
    fecha_fin             DATE         NOT NULL,
    hora_inicio           TIME         NULL,
    hora_fin              TIME         NULL,
    motivo                TEXT         NOT NULL,
    url_soporte           VARCHAR(500) NULL,
    estado                VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE',
    aprobador_id          BIGINT       NULL,
    fecha_resolucion      TIMESTAMPTZ  NULL,
    comentario_resolucion TEXT         NULL,
    CONSTRAINT fk_novedades_empleado FOREIGN KEY (empleado_id) REFERENCES empleados (id),
    CONSTRAINT fk_novedades_tipo FOREIGN KEY (tipo_novedad_id) REFERENCES tipos_novedad (id),
    CONSTRAINT fk_novedades_aprobador FOREIGN KEY (aprobador_id) REFERENCES usuarios (id),
    CONSTRAINT ck_novedades_fechas CHECK (fecha_fin >= fecha_inicio),
    CONSTRAINT ck_novedades_estado CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA', 'CANCELADA')),
    CONSTRAINT ck_novedades_rechazo_comentario CHECK (
        estado <> 'RECHAZADA' OR (comentario_resolucion IS NOT NULL AND length(trim(comentario_resolucion)) > 0)
    )
);

-- 10. ASISTENCIA_DIARIA
CREATE TABLE asistencia_diaria (
    id                 BIGSERIAL PRIMARY KEY,
    empleado_id        BIGINT      NOT NULL,
    fecha              DATE        NOT NULL,
    turno_id           BIGINT      NOT NULL,
    fecha_hora_entrada TIMESTAMPTZ NULL,
    fecha_hora_salida  TIMESTAMPTZ NULL,
    minutos_retardo    INTEGER     NOT NULL DEFAULT 0,
    minutos_trabajados INTEGER     NOT NULL DEFAULT 0,
    estado             VARCHAR(25) NOT NULL,
    novedad_id         BIGINT      NULL,
    observaciones      TEXT        NULL,
    CONSTRAINT uq_asistencia_diaria_empleado_fecha UNIQUE (empleado_id, fecha),
    CONSTRAINT fk_asistencia_empleado FOREIGN KEY (empleado_id) REFERENCES empleados (id),
    CONSTRAINT fk_asistencia_turno FOREIGN KEY (turno_id) REFERENCES turnos (id),
    CONSTRAINT fk_asistencia_novedad FOREIGN KEY (novedad_id) REFERENCES novedades (id),
    CONSTRAINT ck_asistencia_retardo CHECK (minutos_retardo >= 0),
    CONSTRAINT ck_asistencia_trabajados CHECK (minutos_trabajados >= 0),
    CONSTRAINT ck_asistencia_estado CHECK (
        estado IN ('PRESENTE', 'RETARDO', 'AUSENTE', 'JUSTIFICADO', 'INCOMPLETO', 'SALIDA_ANTICIPADA')
    )
);

-- 11. MARCACIONES (bitácora inmutable: únicamente ENTRADA y SALIDA)
CREATE TABLE marcaciones (
    id                     BIGSERIAL PRIMARY KEY,
    asistencia_diaria_id   BIGINT      NOT NULL,
    tipo                   VARCHAR(15) NOT NULL,
    fecha_hora_registro    TIMESTAMPTZ NOT NULL,
    origen                 VARCHAR(40) NOT NULL DEFAULT 'WEB',
    ip_origen              VARCHAR(64) NULL,
    es_ajuste              BOOLEAN     NOT NULL DEFAULT FALSE,
    marcacion_corregida_id BIGINT      NULL,
    registrado_por         BIGINT      NOT NULL,
    motivo_ajuste          TEXT        NULL,
    CONSTRAINT fk_marcaciones_asistencia FOREIGN KEY (asistencia_diaria_id) REFERENCES asistencia_diaria (id),
    CONSTRAINT fk_marcaciones_corregida FOREIGN KEY (marcacion_corregida_id) REFERENCES marcaciones (id),
    CONSTRAINT fk_marcaciones_usuario FOREIGN KEY (registrado_por) REFERENCES usuarios (id),
    CONSTRAINT ck_marcaciones_tipo CHECK (tipo IN ('ENTRADA', 'SALIDA')),
    CONSTRAINT ck_marcaciones_ajuste_motivo CHECK (
        es_ajuste = FALSE OR (motivo_ajuste IS NOT NULL AND length(trim(motivo_ajuste)) >= 10)
    )
);

-- 12. REPORTES_GENERADOS
CREATE TABLE reportes_generados (
    id                BIGSERIAL PRIMARY KEY,
    solicitado_por    BIGINT      NOT NULL,
    departamento_id   BIGINT      NULL,
    tipo_reporte      VARCHAR(50) NOT NULL,
    formato           VARCHAR(15) NOT NULL,
    parametros_filtro JSONB       NULL,
    generado_con_ia   BOOLEAN     NOT NULL DEFAULT FALSE,
    prompt_usuario    TEXT        NULL,
    resumen_ia        TEXT        NULL,
    modelo_ia         VARCHAR(80) NULL,
    estado            VARCHAR(25) NOT NULL DEFAULT 'COMPLETADO',
    creado_en         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_reportes_usuario FOREIGN KEY (solicitado_por) REFERENCES usuarios (id),
    CONSTRAINT fk_reportes_departamento FOREIGN KEY (departamento_id) REFERENCES departamentos (id),
    CONSTRAINT ck_reportes_formato CHECK (formato IN ('JSON', 'CSV', 'PDF'))
);

-- 13. AUDITORIA_EVENTOS
CREATE TABLE auditoria_eventos (
    id               BIGSERIAL PRIMARY KEY,
    usuario_id       BIGINT      NULL,
    entidad          VARCHAR(80) NOT NULL,
    entidad_id       BIGINT      NULL,
    accion           VARCHAR(60) NOT NULL,
    datos_anteriores JSONB       NULL,
    datos_nuevos     JSONB       NULL,
    ip_origen        VARCHAR(64) NULL,
    creado_en        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

-- Índices de consulta y rendimiento
CREATE INDEX idx_empleados_departamento ON empleados (departamento_id);
CREATE INDEX idx_empleados_estado ON empleados (estado);
CREATE INDEX idx_empleado_turnos_emp_inicio ON empleado_turnos (empleado_id, fecha_inicio DESC);
CREATE INDEX idx_asistencia_fecha_estado ON asistencia_diaria (fecha, estado);
CREATE INDEX idx_marcaciones_asistencia_fh ON marcaciones (asistencia_diaria_id, fecha_hora_registro);
CREATE INDEX idx_novedades_empleado_estado ON novedades (empleado_id, estado);
CREATE INDEX idx_auditoria_entidad_fecha ON auditoria_eventos (entidad, creado_en DESC);
