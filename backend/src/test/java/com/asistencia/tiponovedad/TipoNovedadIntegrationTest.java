package com.asistencia.tiponovedad;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
class TipoNovedadIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void deberiaGestionarCatalogoDeTiposDeNovedadYRestringirEscrituraAEmpleado() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");

        MvcResult created = mockMvc.perform(post("/api/v1/tipos-novedad")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "LICENCIA_PATERNIDAD",
                                  "nombre": "Licencia de paternidad",
                                  "descripcion": "Licencia remunerada por nacimiento",
                                  "justificaAusencia": true,
                                  "esRemunerada": true,
                                  "requiereSoporte": true,
                                  "requiereAprobacion": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("LICENCIA_PATERNIDAD"))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Empleado puede leer catálogo activo, pero NO puede crear (403)
        mockMvc.perform(get("/api/v1/tipos-novedad?soloActivos=true")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItem("LICENCIA_PATERNIDAD")));

        mockMvc.perform(post("/api/v1/tipos-novedad")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"OTRO\",\"nombre\":\"Otro\"}"))
                .andExpect(status().isForbidden());

        // Inactivar tipo -> desaparece de soloActivos=true
        mockMvc.perform(patch("/api/v1/tipos-novedad/" + id + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mockMvc.perform(get("/api/v1/tipos-novedad?soloActivos=true")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", not(hasItem("LICENCIA_PATERNIDAD"))));
    }
}
