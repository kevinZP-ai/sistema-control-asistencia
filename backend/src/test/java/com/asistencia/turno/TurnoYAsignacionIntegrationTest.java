package com.asistencia.turno;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TurnoYAsignacionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaCrearTurnoSinToleranciaYValidarHorarioYCalendario() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        mockMvc.perform(post("/api/v1/turnos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Turno Tarde Soporte",
                                  "horaEntrada": "09:00:00",
                                  "horaSalida": "18:00:00",
                                  "diasLaborables": [1, 2, 3, 4, 5]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Turno Tarde Soporte"))
                .andExpect(jsonPath("$.diasLaborables", contains(1, 2, 3, 4, 5)))
                .andExpect(jsonPath("$.toleranciaMinutos").doesNotExist());

        // Horario inválido (salida <= entrada) -> 400 Bad Request
        mockMvc.perform(post("/api/v1/turnos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Turno Invalido",
                                  "horaEntrada": "18:00:00",
                                  "horaSalida": "08:00:00",
                                  "diasLaborables": [1, 2]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deberiaCerrarTurnoAnteriorAutomaticamenteYRechazarSolapamientos() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        Long empId = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'", Long.class);
        Long turnoOpsId = jdbcTemplate.queryForObject("SELECT id FROM turnos WHERE nombre = 'Turno Mañana Operaciones'", Long.class);

        // Asignar nuevo turno desde 2026-04-01 -> cierra el previo (2026-01-01) en 2026-03-31
        mockMvc.perform(post("/api/v1/empleados/" + empId + "/turnos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"turnoId\":" + turnoOpsId + ",\"fechaInicio\":\"2026-04-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fechaInicio").value("2026-04-01"))
                .andExpect(jsonPath("$.fechaFin").value(nullValue()));

        // Verificar historial completo con cierre automático exacto
        mockMvc.perform(get("/api/v1/empleados/" + empId + "/turnos")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].fechaInicio").value("2026-04-01"))
                .andExpect(jsonPath("$[0].fechaFin").value(nullValue()))
                .andExpect(jsonPath("$[1].fechaInicio").value("2026-01-01"))
                .andExpect(jsonPath("$[1].fechaFin").value("2026-03-31"));

        // Intentar solapamiento (fecha anterior/igual a la vigencia actual) -> 409 Conflict
        mockMvc.perform(post("/api/v1/empleados/" + empId + "/turnos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"turnoId\":" + turnoOpsId + ",\"fechaInicio\":\"2026-02-15\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void deberiaAplicarRbacEnHistorialDeTurnosYPermitirAlSupervisorVerSuPropioHistorial() throws Exception {
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        Long emp1Id = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'", Long.class);
        Long emp2Id = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'", Long.class);
        Long emp3Id = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'", Long.class);
        Long rrhhDepId = jdbcTemplate.queryForObject("SELECT id FROM departamentos WHERE codigo = 'RRHH'", Long.class);

        // Empleado puede ver su propio historial, pero NO el de otro empleado (403)
        mockMvc.perform(get("/api/v1/empleados/" + emp3Id + "/turnos")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/empleados/" + emp1Id + "/turnos")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        // Supervisor no puede ver historial de EMP-001 (RRHH) -> 403
        mockMvc.perform(get("/api/v1/empleados/" + emp1Id + "/turnos")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());

        // I5: Aunque el supervisor pertenezca a otro departamento (RRHH) mientras supervisa TEC, debe poder ver SU propio historial
        jdbcTemplate.update("UPDATE empleados SET departamento_id = ? WHERE id = ?", rrhhDepId, emp2Id);
        mockMvc.perform(get("/api/v1/empleados/" + emp2Id + "/turnos")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk());
    }
}
