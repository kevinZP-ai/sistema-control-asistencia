package com.asistencia.reporte;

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

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReporteIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaCalcularKpisExactosPorDepartamentoTiposDeReporteYValidarRangoYRbac() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");
        Long rrhhDepId = jdbcTemplate.queryForObject("SELECT id FROM departamentos WHERE codigo = 'RRHH'", Long.class);

        // 1. EMPLEADO no puede acceder a reportes -> 403
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2026-12-14&hasta=2026-12-24")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        // 2. SUPERVISOR no puede filtrar por un departamento que no supervisa -> 403
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2026-12-14&hasta=2026-12-24&departamentoId=" + rrhhDepId)
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());

        // 3. Rangos inválidos (> 366 días o invertido) -> 400 Bad Request (Review Focus #4)
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2025-01-01&hasta=2026-12-24")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2026-12-24&hasta=2026-12-14")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isBadRequest());

        // 4. Análisis exacto del periodo 2026-12-14..2026-12-24 (V3: 27 jornadas esperadas, 22 a tiempo, 3 retardos => 88.0%, 1 ausente => 3.7%)
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2026-12-14&hasta=2026-12-24&tipoReporte=ASISTENCIA")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis.jornadasEsperadas").value(27))
                .andExpect(jsonPath("$.kpis.totalRetardos").value(3))
                .andExpect(jsonPath("$.kpis.totalAusencias").value(1))
                .andExpect(jsonPath("$.kpis.totalJustificados").value(1))
                .andExpect(jsonPath("$.kpis.porcentajePuntualidad").value(88.0))
                .andExpect(jsonPath("$.kpis.tasaAusentismo").value(3.7))
                .andExpect(jsonPath("$.porDepartamento", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.tendenciaSemanal", not(empty())))
                .andExpect(jsonPath("$.detalle.content", not(empty())));

        // 5. Filtro tipoReporte=RETARDOS devuelve únicamente los 3 retardos
        mockMvc.perform(get("/api/v1/reportes/analisis?desde=2026-12-14&hasta=2026-12-24&tipoReporte=RETARDOS")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalle.content", hasSize(3)));
    }

    @Test
    void deberiaExportarCsvConBomAntiFormulaPdfValidoYResumenIaConDegradacionElegante() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        // Inyectar fórmula maliciosa en observaciones para validar saneamiento CSV (Review Focus #4)
        jdbcTemplate.update(
                "UPDATE asistencia_diaria SET observaciones = '=CMD|''/C calc''!A0' " +
                "WHERE fecha = DATE '2026-12-24' AND estado = 'AUSENTE'"
        );

        // 1. Exportar CSV UTF-8 con BOM y fórmula neutralizada
        MvcResult csvRes = mockMvc.perform(get("/api/v1/reportes/exportar/csv?desde=2026-12-14&hasta=2026-12-24")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString(".csv")))
                .andReturn();

        byte[] csvBytes = csvRes.getResponse().getContentAsByteArray();
        assertThat(csvBytes.length).isGreaterThan(3);
        assertThat(csvBytes[0]).isEqualTo((byte) 0xEF);
        assertThat(csvBytes[1]).isEqualTo((byte) 0xBB);
        assertThat(csvBytes[2]).isEqualTo((byte) 0xBF);
        String csvText = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
        assertThat(csvText).contains("'=CMD");

        // 2. Exportar PDF válido (%PDF-)
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/reportes/exportar/pdf?desde=2026-12-14&hasta=2026-12-24")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString(".pdf")))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // 3. Resumen IA con degradación elegante (Ollama desactivado en test) -> 200 OK y persistido en historial
        mockMvc.perform(post("/api/v1/reportes/resumen-ia")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "desde": "2026-12-14",
                                  "hasta": "2026-12-24",
                                  "promptUsuario": "Dame un resumen ejecutivo de puntualidad y retardos"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reporteId").isNumber())
                .andExpect(jsonPath("$.modeloIa").value("fallback-analitico-local"))
                .andExpect(jsonPath("$.iaLlmDisponible").value(false))
                .andExpect(jsonPath("$.resumenIa", containsString("88.0%")));

        // 4. Historial de reportes generados incluye CSV, PDF y Resumen IA
        mockMvc.perform(get("/api/v1/reportes/historial")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(3))));
    }
}
