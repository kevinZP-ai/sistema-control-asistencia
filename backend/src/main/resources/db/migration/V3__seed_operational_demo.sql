-- ============================================================================
-- V3__seed_operational_demo.sql
-- Datos operativos históricos de demostración (diciembre 2026) sobre los
-- empleados semilla existentes (EMP-001, EMP-002, EMP-003).
-- No altera catálogos ni conteos de departamentos/empleados de V2.
-- ============================================================================

-- 1. Novedades iniciales (1 aprobada histórica + 2 pendientes para bandeja)
INSERT INTO novedades (
    empleado_id, tipo_novedad_id, fecha_inicio, fecha_fin,
    motivo, estado, aprobador_id, fecha_resolucion, comentario_resolucion
) VALUES
    (
        (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'),
        (SELECT id FROM tipos_novedad WHERE codigo = 'PERMISO_REMUNERADO'),
        DATE '2026-12-16', DATE '2026-12-16',
        'Cita médica odontológica programada con orden EPS',
        'APROBADA',
        (SELECT id FROM usuarios WHERE email = 'supervisor@empresa.com'),
        TIMESTAMPTZ '2026-12-15 16:20:00-05',
        'Aprobado por el líder de Tecnología'
    ),
    (
        (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'),
        (SELECT id FROM tipos_novedad WHERE codigo = 'PERMISO_REMUNERADO'),
        DATE '2026-12-30', DATE '2026-12-30',
        'Diligencia personal bancaria con cita confirmada en horario laboral',
        'PENDIENTE',
        NULL, NULL, NULL
    ),
    (
        (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'),
        (SELECT id FROM tipos_novedad WHERE codigo = 'VACACIONES'),
        DATE '2027-01-12', DATE '2027-01-15',
        'Solicitud de 4 días hábiles de vacaciones programadas',
        'PENDIENTE',
        NULL, NULL, NULL
    );

-- 2. Asistencia diaria histórica (14 al 24 de diciembre de 2026, días hábiles no festivos)
-- Turno Administrativo: 08:00 - 17:00 (sin tolerancia)
INSERT INTO asistencia_diaria (
    empleado_id, fecha, turno_id, fecha_hora_entrada, fecha_hora_salida,
    minutos_retardo, minutos_trabajados, estado, novedad_id, observaciones
) VALUES
    -- EMP-001 (Laura Mendoza - RRHH)
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-14', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-14 07:55:12-05', TIMESTAMPTZ '2026-12-14 17:04:10-05', 0, 548, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-15', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-15 07:58:05-05', TIMESTAMPTZ '2026-12-15 17:01:40-05', 0, 543, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-16', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-16 07:54:30-05', TIMESTAMPTZ '2026-12-16 17:02:15-05', 0, 547, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-17', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-17 07:59:11-05', TIMESTAMPTZ '2026-12-17 17:00:50-05', 0, 541, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-18', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-18 07:56:44-05', TIMESTAMPTZ '2026-12-18 17:05:22-05', 0, 548, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-21', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-21 07:57:02-05', TIMESTAMPTZ '2026-12-21 17:03:18-05', 0, 546, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-22', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-22 07:52:19-05', TIMESTAMPTZ '2026-12-22 17:01:05-05', 0, 548, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-23', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-23 07:58:55-05', TIMESTAMPTZ '2026-12-23 17:02:44-05', 0, 543, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'), DATE '2026-12-24', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-24 07:55:00-05', TIMESTAMPTZ '2026-12-24 17:00:12-05', 0, 545, 'PRESENTE', NULL, NULL),

    -- EMP-002 (Carlos Ramírez - Tecnología / Supervisor)
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-14', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-14 07:56:18-05', TIMESTAMPTZ '2026-12-14 17:10:00-05', 0, 553, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-15', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-15 07:59:40-05', TIMESTAMPTZ '2026-12-15 17:06:15-05', 0, 546, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-16', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-16 07:53:22-05', TIMESTAMPTZ '2026-12-16 17:01:33-05', 0, 548, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-17', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-17 07:57:09-05', TIMESTAMPTZ '2026-12-17 17:02:41-05', 0, 545, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-18', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-18 07:58:31-05', TIMESTAMPTZ '2026-12-18 17:04:00-05', 0, 545, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-21', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-21 08:09:20-05', TIMESTAMPTZ '2026-12-21 17:12:00-05', 10, 542, 'RETARDO', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-22', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-22 07:55:47-05', TIMESTAMPTZ '2026-12-22 17:03:11-05', 0, 547, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-23', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-23 07:56:15-05', TIMESTAMPTZ '2026-12-23 17:00:40-05', 0, 544, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'), DATE '2026-12-24', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-24 07:58:10-05', NULL, 0, 0, 'INCOMPLETO', NULL, 'Cierre diario sin marcación de salida'),

    -- EMP-003 (Mateo Vargas - Tecnología / Empleado)
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-14', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-14 07:57:12-05', TIMESTAMPTZ '2026-12-14 17:03:40-05', 0, 546, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-15', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-15 08:14:09-05', TIMESTAMPTZ '2026-12-15 17:16:22-05', 15, 542, 'RETARDO', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-16', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), NULL, NULL, 0, 0, 'JUSTIFICADO', (SELECT id FROM novedades WHERE empleado_id = (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003') AND fecha_inicio = DATE '2026-12-16' LIMIT 1), 'Justificado por permiso remunerado aprobado'),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-17', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-17 07:55:48-05', TIMESTAMPTZ '2026-12-17 17:01:15-05', 0, 545, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-18', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-18 07:59:04-05', TIMESTAMPTZ '2026-12-18 17:00:51-05', 0, 541, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-21', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-21 07:54:33-05', TIMESTAMPTZ '2026-12-21 17:02:18-05', 0, 547, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-22', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-22 08:18:45-05', TIMESTAMPTZ '2026-12-22 17:05:10-05', 19, 526, 'RETARDO', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-23', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), TIMESTAMPTZ '2026-12-23 07:59:50-05', TIMESTAMPTZ '2026-12-23 17:01:02-05', 0, 541, 'PRESENTE', NULL, NULL),
    ((SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'), DATE '2026-12-24', (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'), NULL, NULL, 0, 0, 'AUSENTE', NULL, 'Cierre diario sin registro de asistencia ni novedad aprobada');

-- 3. Bitácora inmutable de marcaciones correspondiente a cada entrada y salida
INSERT INTO marcaciones (asistencia_diaria_id, tipo, fecha_hora_registro, origen, ip_origen, es_ajuste, registrado_por)
SELECT a.id, 'ENTRADA', a.fecha_hora_entrada, 'WEB', '127.0.0.1', FALSE, e.usuario_id
FROM asistencia_diaria a
JOIN empleados e ON e.id = a.empleado_id
WHERE a.fecha_hora_entrada IS NOT NULL;

INSERT INTO marcaciones (asistencia_diaria_id, tipo, fecha_hora_registro, origen, ip_origen, es_ajuste, registrado_por)
SELECT a.id, 'SALIDA', a.fecha_hora_salida, 'WEB', '127.0.0.1', FALSE, e.usuario_id
FROM asistencia_diaria a
JOIN empleados e ON e.id = a.empleado_id
WHERE a.fecha_hora_salida IS NOT NULL;
