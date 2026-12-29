package com.asistencia;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OpenApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void deberiaExponerDocumentacionOpenApiConTodosLosModulosYEsquemaJwt() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API REST - Sistema de Control de Asistencia"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/me']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/departamentos']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/empleados']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/turnos']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/empleados/{empleadoId}/turnos']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/dias-festivos']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tipos-novedad']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auditoria']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/sistema/hora-oficial']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/marcaciones']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/asistencia/panel-diario']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/novedades']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/reportes/analisis']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/reportes/resumen-ia']").exists());
    }

    @Test
    void deberiaRestringirConsultaDeAuditoriaExclusivamenteAAdminSistema() throws Exception {
        String tokenAdmin = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "admin.ti@empresa.com", "Admin123*");
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        mockMvc.perform(get("/api/v1/auditoria")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mockMvc.perform(get("/api/v1/auditoria")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isForbidden());
    }
}
