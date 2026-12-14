package com.asistencia;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaCrearLas13TablasDelModeloErSinColumnaTolerancia() {
        List<String> tablas = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables " +
                "WHERE table_schema = 'public' AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'",
                String.class
        );

        assertThat(tablas).containsExactlyInAnyOrder(
                "usuarios", "departamentos", "empleados", "turnos", "turno_dias",
                "empleado_turnos", "dias_festivos", "tipos_novedad", "novedades",
                "asistencia_diaria", "marcaciones", "reportes_generados", "auditoria_eventos"
        );

        Integer colTolerancia = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = 'public' AND table_name = 'turnos' AND column_name LIKE '%tolerancia%'",
                Integer.class
        );
        assertThat(colTolerancia).isZero();
    }

    @Test
    void deberiaImpedirSolapamientoDeVigenciasEnEmpleadoTurnosConBtreeGist() {
        Long empId = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'", Long.class);
        Long turnoId = jdbcTemplate.queryForObject("SELECT id FROM turnos WHERE nombre = 'Turno Administrativo'", Long.class);
        Long rrhhId = jdbcTemplate.queryForObject("SELECT id FROM usuarios WHERE email = 'rrhh@empresa.com'", Long.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO empleado_turnos (empleado_id, turno_id, fecha_inicio, fecha_fin, asignado_por) " +
                "VALUES (?, ?, DATE '2026-06-01', NULL, ?)",
                empId, turnoId, rrhhId
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}
