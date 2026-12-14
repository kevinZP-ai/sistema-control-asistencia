-- ============================================================================
-- V2__seed_data.sql
-- Datos semilla iniciales (contraseña demo de cuentas base: Admin123*)
-- ============================================================================

-- Usuarios base (BCrypt hash verificado para 'Admin123*')
INSERT INTO usuarios (email, password_hash, rol, activo) VALUES
    ('admin.ti@empresa.com',   '$2a$10$yRpVaQ2m2Rd7OYqtYZY1JO4fDRrab1ixqwgKrsZiW1shaJpN6gqvm', 'ADMIN_SISTEMA', TRUE),
    ('rrhh@empresa.com',       '$2a$10$yRpVaQ2m2Rd7OYqtYZY1JO4fDRrab1ixqwgKrsZiW1shaJpN6gqvm', 'ADMIN_RRHH',    TRUE),
    ('supervisor@empresa.com', '$2a$10$yRpVaQ2m2Rd7OYqtYZY1JO4fDRrab1ixqwgKrsZiW1shaJpN6gqvm', 'SUPERVISOR',    TRUE),
    ('empleado@empresa.com',   '$2a$10$yRpVaQ2m2Rd7OYqtYZY1JO4fDRrab1ixqwgKrsZiW1shaJpN6gqvm', 'EMPLEADO',      TRUE);

-- Departamentos iniciales
INSERT INTO departamentos (codigo, nombre, descripcion, activo) VALUES
    ('RRHH', 'Recursos Humanos', 'Gestión de talento humano, horarios y novedades', TRUE),
    ('TEC',  'Tecnología',       'Desarrollo de software e infraestructura',        TRUE),
    ('OPS',  'Operaciones',      'Operación diaria y logística',                    TRUE);

-- Empleados base (admin.ti@empresa.com permanece sin perfil de empleado: relación 1:0..1)
INSERT INTO empleados (usuario_id, departamento_id, codigo_empleado, documento_identidad, nombres, apellidos, cargo, telefono, fecha_ingreso, estado)
VALUES
    (
        (SELECT id FROM usuarios WHERE email = 'rrhh@empresa.com'),
        (SELECT id FROM departamentos WHERE codigo = 'RRHH'),
        'EMP-001', '1020784312', 'Laura', 'Mendoza', 'Administradora de RR.HH.', '3001112233', DATE '2025-01-15', 'ACTIVO'
    ),
    (
        (SELECT id FROM usuarios WHERE email = 'supervisor@empresa.com'),
        (SELECT id FROM departamentos WHERE codigo = 'TEC'),
        'EMP-002', '1032459810', 'Carlos', 'Ramírez', 'Líder de Tecnología', '3004445566', DATE '2025-02-01', 'ACTIVO'
    ),
    (
        (SELECT id FROM usuarios WHERE email = 'empleado@empresa.com'),
        (SELECT id FROM departamentos WHERE codigo = 'TEC'),
        'EMP-003', '1018940221', 'Mateo', 'Vargas', 'Desarrollador Backend', '3007778899', DATE '2025-03-10', 'ACTIVO'
    );

-- Asignar supervisor al departamento de Tecnología
UPDATE departamentos
SET supervisor_id = (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002')
WHERE codigo = 'TEC';

-- Turnos base (sin tiempo de tolerancia)
INSERT INTO turnos (nombre, hora_entrada, hora_salida, activo) VALUES
    ('Turno Administrativo',     TIME '08:00:00', TIME '17:00:00', TRUE),
    ('Turno Mañana Operaciones', TIME '07:00:00', TIME '16:00:00', TRUE);

-- Días laborables por turno (1=Lunes .. 7=Domingo)
INSERT INTO turno_dias (turno_id, dia_semana)
SELECT t.id, d.dia
FROM turnos t
CROSS JOIN (VALUES (1), (2), (3), (4), (5)) AS d(dia)
WHERE t.nombre = 'Turno Administrativo';

INSERT INTO turno_dias (turno_id, dia_semana)
SELECT t.id, d.dia
FROM turnos t
CROSS JOIN (VALUES (1), (2), (3), (4), (5), (6)) AS d(dia)
WHERE t.nombre = 'Turno Mañana Operaciones';

-- Asignación histórica inicial de turnos
INSERT INTO empleado_turnos (empleado_id, turno_id, fecha_inicio, fecha_fin, asignado_por)
SELECT e.id,
       (SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'),
       DATE '2026-01-01',
       NULL,
       (SELECT id FROM usuarios WHERE email = 'rrhh@empresa.com')
FROM empleados e;

-- Días festivos oficiales de referencia (2026)
INSERT INTO dias_festivos (fecha, nombre, descripcion, activo) VALUES
    (DATE '2026-01-01', 'Año Nuevo',                   'Festivo nacional', TRUE),
    (DATE '2026-05-01', 'Día del Trabajo',             'Festivo nacional', TRUE),
    (DATE '2026-07-20', 'Día de la Independencia',     'Festivo nacional', TRUE),
    (DATE '2026-08-07', 'Batalla de Boyacá',           'Festivo nacional', TRUE),
    (DATE '2026-12-08', 'Día de la Inmaculada Concepción', 'Festivo nacional', TRUE),
    (DATE '2026-12-25', 'Navidad',                     'Festivo nacional', TRUE);

-- Catálogo inicial de tipos de novedad
INSERT INTO tipos_novedad (codigo, nombre, descripcion, justifica_ausencia, es_remunerada, requiere_soporte, requiere_aprobacion, activo) VALUES
    ('INCAPACIDAD_MEDICA',    'Incapacidad médica',    'Incapacidad emitida por EPS o médico tratante',        TRUE,  TRUE,  TRUE,  TRUE, TRUE),
    ('VACACIONES',            'Vacaciones',            'Periodo de descanso anual remunerado',                 TRUE,  TRUE,  FALSE, TRUE, TRUE),
    ('PERMISO_REMUNERADO',    'Permiso remunerado',    'Ausencia justificada con goce de salario',             TRUE,  TRUE,  FALSE, TRUE, TRUE),
    ('PERMISO_NO_REMUNERADO', 'Permiso no remunerado', 'Ausencia autorizada sin goce de salario',              TRUE,  FALSE, FALSE, TRUE, TRUE),
    ('CALAMIDAD',             'Calamidad doméstica',   'Situación familiar urgente debidamente soportada',     TRUE,  TRUE,  TRUE,  TRUE, TRUE),
    ('OLVIDO_MARCACION',      'Olvido de marcación',   'Solicitud de ajuste manual por olvido de entrada/salida', FALSE, TRUE,  FALSE, TRUE, TRUE);
