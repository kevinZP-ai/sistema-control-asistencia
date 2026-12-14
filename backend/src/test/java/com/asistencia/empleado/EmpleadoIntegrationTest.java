package com.asistencia.empleado;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmpleadoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaCrearBuscarValidarUnicidadEInactivarLogicamenteBloqueandoAcceso() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        Long tecId = jdbcTemplate.queryForObject("SELECT id FROM departamentos WHERE codigo = 'TEC'", Long.class);

        String payload = """
                {
                  "departamentoId": %d,
                  "codigoEmpleado": "EMP-900",
                  "documentoIdentidad": "9988776655",
                  "nombres": "Sofía",
                  "apellidos": "Herrera",
                  "cargo": "Analista QA",
                  "telefono": "3109998877",
                  "fechaIngreso": "2026-01-10",
                  "email": "sofia.herrera@empresa.com",
                  "password": "Sofia123*",
                  "rol": "EMPLEADO"
                }
                """.formatted(tecId);

        MvcResult created = mockMvc.perform(post("/api/v1/empleados")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoEmpleado").value("EMP-900"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andReturn();

        long empId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicar documento -> 409 Conflict
        mockMvc.perform(post("/api/v1/empleados")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replace("EMP-900", "EMP-901").replace("sofia.herrera@", "otra@")))
                .andExpect(status().isConflict());

        // Búsqueda por nombre
        mockMvc.perform(get("/api/v1/empleados?q=Sofía")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigoEmpleado").value("EMP-900"));

        // Inactivación lógica con fecha_retiro conserva registro pero bloquea cuenta de usuario
        mockMvc.perform(patch("/api/v1/empleados/" + empId + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaRetiro\":\"2026-06-30\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO"))
                .andExpect(jsonPath("$.fechaRetiro").value("2026-06-30"));

        // Login del empleado retirado debe rechazarse (401)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sofia.herrera@empresa.com\",\"password\":\"Sofia123*\"}"))
                .andExpect(status().isUnauthorized());

        // Evento de auditoría registrado
        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auditoria_eventos WHERE entidad = 'EMPLEADOS' AND entidad_id = ? AND accion = 'INACTIVAR'",
                Integer.class, empId
        );
        assertThat(auditCount).isGreaterThanOrEqualTo(1);
    }

    @Test
    void deberiaRestringirListadoDeEmpleadosPorRol() throws Exception {
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");

        // Supervisor solo ve personal de TEC (EMP-002 y EMP-003), NO a EMP-001 (RRHH)
        mockMvc.perform(get("/api/v1/empleados")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].codigoEmpleado", containsInAnyOrder("EMP-002", "EMP-003")));

        // Empleado recibe 403 Forbidden
        mockMvc.perform(get("/api/v1/empleados")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        // Supervisor no puede consultar empleado de un departamento que no supervisa (EMP-001 en RRHH) -> 403
        Long empRrhhId = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-001'", Long.class);
        mockMvc.perform(get("/api/v1/empleados/" + empRrhhId)
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());
    }

    @Test
    void deberiaImpedirEscaladaAAdminSistemaInactivarSupervisorActivoYValidarParametros() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        Long tecId = jdbcTemplate.queryForObject("SELECT id FROM departamentos WHERE codigo = 'TEC'", Long.class);
        Long supervisorEmpId = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'", Long.class);

        // C1: ADMIN_RRHH no puede crear una cuenta ADMIN_SISTEMA -> 403 Forbidden
        String payloadAdminTi = """
                {
                  "departamentoId": %d,
                  "codigoEmpleado": "EMP-999",
                  "documentoIdentidad": "1122334455",
                  "nombres": "Intento",
                  "apellidos": "Escalada",
                  "cargo": "Admin",
                  "fechaIngreso": "2026-01-10",
                  "email": "escalada@empresa.com",
                  "password": "Password123*",
                  "rol": "ADMIN_SISTEMA"
                }
                """.formatted(tecId);
        mockMvc.perform(post("/api/v1/empleados")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadAdminTi))
                .andExpect(status().isForbidden());

        // I3: No se puede inactivar a un empleado que actualmente supervisa un departamento activo -> 409 Conflict
        mockMvc.perform(patch("/api/v1/empleados/" + supervisorEmpId + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaRetiro\":\"2026-06-30\"}"))
                .andExpect(status().isConflict());

        // I4: Parámetro enum inválido -> 400 Bad Request (no 500)
        mockMvc.perform(get("/api/v1/empleados?estado=INEXISTENTE")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isBadRequest());
    }
}
