package com.asistencia.festivo;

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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DiaFestivoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void deberiaCrearImpedirDuplicadoListarPorAnioEInactivarDiaFestivo() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        MvcResult created = mockMvc.perform(post("/api/v1/dias-festivos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fecha\":\"2026-11-02\",\"nombre\":\"Día de Todos los Santos\",\"descripcion\":\"Festivo nacional\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fecha").value("2026-11-02"))
                .andExpect(jsonPath("$.activo").value(true))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicado en fecha existente (2026-12-08 semilla) -> 409 Conflict
        mockMvc.perform(post("/api/v1/dias-festivos")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fecha\":\"2026-12-08\",\"nombre\":\"Duplicado\"}"))
                .andExpect(status().isConflict());

        // Listar por año
        mockMvc.perform(get("/api/v1/dias-festivos?anio=2026")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fecha", hasItem("2026-11-02")));

        // Inactivar
        mockMvc.perform(patch("/api/v1/dias-festivos/" + id + "/inactivar")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        // I4: Año fuera de rango -> 400 Bad Request, método HTTP no soportado -> 405 Method Not Allowed
        mockMvc.perform(get("/api/v1/dias-festivos?anio=999999999")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/dias-festivos/" + id)
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isMethodNotAllowed());
    }
}
