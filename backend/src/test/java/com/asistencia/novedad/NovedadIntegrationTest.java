package com.asistencia.novedad;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NovedadIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deberiaValidarSoporteMagicBytesEvitarSolapamientoYAprobarSincronizandoSinFestivos() throws Exception {
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");

        Long incapacidadId = jdbcTemplate.queryForObject(
                "SELECT id FROM tipos_novedad WHERE codigo = 'INCAPACIDAD_MEDICA'", Long.class);
        Long emp3Id = jdbcTemplate.queryForObject(
                "SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'", Long.class);

        // 1. Sin soporte obligatorio -> 400 Bad Request
        mockMvc.perform(multipart("/api/v1/novedades")
                        .param("tipoNovedadId", incapacidadId.toString())
                        .param("fechaInicio", "2026-12-23")
                        .param("fechaFin", "2026-12-28")
                        .param("motivo", "Incapacidad médica certificada por EPS")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isBadRequest());

        // 2. Archivo con extensión .pdf pero magic bytes falsos -> 400 Bad Request (Review Focus #2)
        MockMultipartFile fakePdf = new MockMultipartFile(
                "soporte", "malware.pdf", "application/pdf", "MZ_FAKE_BINARY_CONTENT".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/novedades")
                        .file(fakePdf)
                        .param("tipoNovedadId", incapacidadId.toString())
                        .param("fechaInicio", "2026-12-23")
                        .param("fechaFin", "2026-12-28")
                        .param("motivo", "Incapacidad médica certificada por EPS")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isBadRequest());

        // 3. PDF real (%PDF-1.4) sobre rango que cruza festivo 2026-12-25 y fin de semana 26-27 -> 201 PENDIENTE
        MockMultipartFile validPdf = new MockMultipartFile(
                "soporte", "incapacidad_eps.pdf", "application/pdf", "%PDF-1.4\n%fake-valid-pdf\n%%EOF".getBytes(StandardCharsets.UTF_8));
        MvcResult created = mockMvc.perform(multipart("/api/v1/novedades")
                        .file(validPdf)
                        .param("tipoNovedadId", incapacidadId.toString())
                        .param("fechaInicio", "2026-12-23")
                        .param("fechaFin", "2026-12-28")
                        .param("motivo", "Incapacidad médica certificada por EPS por cuadro viral")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.tieneSoporte").value(true))
                .andReturn();

        long novedadId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // 4. Solapamiento con novedad PENDIENTE existente -> 409 Conflict
        mockMvc.perform(multipart("/api/v1/novedades")
                        .file(validPdf)
                        .param("tipoNovedadId", incapacidadId.toString())
                        .param("fechaInicio", "2026-12-24")
                        .param("fechaFin", "2026-12-24")
                        .param("motivo", "Solapamiento")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isConflict());

        // 5. Descarga de soporte autorizada para dueño y supervisor, denegada (403) para empleado ajeno (Review Focus #2)
        mockMvc.perform(get("/api/v1/novedades/" + novedadId + "/soporte")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF));

        MvcResult rrhhOwn = mockMvc.perform(multipart("/api/v1/novedades")
                        .file(validPdf)
                        .param("tipoNovedadId", incapacidadId.toString())
                        .param("fechaInicio", "2027-03-02")
                        .param("fechaFin", "2027-03-02")
                        .param("motivo", "Incapacidad propia de RRHH para prueba RBAC soporte")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isCreated())
                .andReturn();
        long rrhhNovId = objectMapper.readTree(rrhhOwn.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/novedades/" + rrhhNovId + "/soporte")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        // 6. Aprobación por SUPERVISOR sincroniza días hábiles (23, 24, 28) a JUSTIFICADO y OMITE festivo 25 y fin de semana 26-27 (Review Focus #3)
        mockMvc.perform(patch("/api/v1/novedades/" + novedadId + "/aprobar")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comentarioResolucion\":\"Soporte médico validado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));

        String estado28 = jdbcTemplate.queryForObject(
                "SELECT estado FROM asistencia_diaria WHERE empleado_id = ? AND fecha = DATE '2026-12-28'",
                String.class, emp3Id);
        assertThat(estado28).isEqualTo("JUSTIFICADO");

        Integer festivoYFinDeSemana = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM asistencia_diaria WHERE empleado_id = ? AND fecha IN (DATE '2026-12-25', DATE '2026-12-26', DATE '2026-12-27')",
                Integer.class, emp3Id);
        assertThat(festivoYFinDeSemana).isZero();

        // 7. No se puede cancelar una novedad ya APROBADA -> 409 Conflict
        mockMvc.perform(patch("/api/v1/novedades/" + novedadId + "/cancelar")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isConflict());

        // 8. Contadores visibles para RRHH
        mockMvc.perform(get("/api/v1/novedades/contadores")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aprobadas").isNumber());
    }

    @Test
    void deberiaImpedirAutoAprobacionExigirComentarioEnRechazoYPermitirCancelarPendiente() throws Exception {
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");

        Long novSupPropiaId = jdbcTemplate.queryForObject(
                "SELECT id FROM novedades WHERE empleado_id = (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-002') AND estado = 'PENDIENTE' LIMIT 1",
                Long.class);
        Long novEmpPendienteId = jdbcTemplate.queryForObject(
                "SELECT id FROM novedades WHERE empleado_id = (SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003') AND estado = 'PENDIENTE' LIMIT 1",
                Long.class);
        Long permisoId = jdbcTemplate.queryForObject(
                "SELECT id FROM tipos_novedad WHERE codigo = 'PERMISO_REMUNERADO'", Long.class);

        // Supervisor NO puede auto-aprobar su propia solicitud -> 403 Forbidden
        mockMvc.perform(patch("/api/v1/novedades/" + novSupPropiaId + "/aprobar")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Rechazar sin comentario -> 400 Bad Request
        mockMvc.perform(patch("/api/v1/novedades/" + novEmpPendienteId + "/rechazar")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comentarioResolucion\":\"   \"}"))
                .andExpect(status().isBadRequest());

        // Rechazar con comentario -> 200 RECHAZADA
        mockMvc.perform(patch("/api/v1/novedades/" + novEmpPendienteId + "/rechazar")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comentarioResolucion\":\"Se requiere cobertura de turno ese día\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));

        // Empleado crea nueva solicitud PENDIENTE y la cancela -> 200 CANCELADA
        MvcResult created = mockMvc.perform(multipart("/api/v1/novedades")
                        .param("tipoNovedadId", permisoId.toString())
                        .param("fechaInicio", "2027-02-02")
                        .param("fechaFin", "2027-02-02")
                        .param("motivo", "Trámite personal programado")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isCreated())
                .andReturn();
        long cancelableId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/novedades/" + cancelableId + "/cancelar")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }
}
