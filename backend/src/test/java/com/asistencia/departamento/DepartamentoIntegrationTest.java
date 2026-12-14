package com.asistencia.departamento;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.JsonNode;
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
class DepartamentoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaCrearActualizarAsignarSupervisorEInactivarDepartamentoVacio() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        MvcResult created = mockMvc.perform(post("/api/v1/departamentos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"FIN\",\"nombre\":\"Finanzas\",\"descripcion\":\"Área contable\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("FIN"))
                .andExpect(jsonPath("$.activo").value(true))
                .andReturn();

        long depId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicado debe responder 409 Conflict
        mockMvc.perform(post("/api/v1/departamentos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"FIN\",\"nombre\":\"Otra Finanzas\"}"))
                .andExpect(status().isConflict());

        // Asignar supervisor activo
        Long empActivoId = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002'", Long.class);
        mockMvc.perform(patch("/api/v1/departamentos/" + depId + "/supervisor")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supervisorId\":" + empActivoId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supervisorId").value(empActivoId));

        // Inactivar departamento sin empleados activos -> OK
        mockMvc.perform(patch("/api/v1/departamentos/" + depId + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void deberiaImpedirInactivarDepartamentoConEmpleadosActivos() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        Long tecId = jdbcTemplate.queryForObject("SELECT id FROM departamentos WHERE codigo = 'TEC'", Long.class);

        mockMvc.perform(patch("/api/v1/departamentos/" + tecId + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void deberiaRestringirAlcanceDeSupervisorYDenegarAEmpleado() throws Exception {
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");

        // Supervisor solo visualiza su(s) departamento(s) supervisado(s): TEC
        mockMvc.perform(get("/api/v1/departamentos")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].codigo").value("TEC"));

        // Empleado recibe 403 Forbidden
        mockMvc.perform(post("/api/v1/departamentos")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"MKT\",\"nombre\":\"Marketing\"}"))
                .andExpect(status().isForbidden());
    }
}
