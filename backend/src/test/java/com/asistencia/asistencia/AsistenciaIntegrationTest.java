package com.asistencia.asistencia;

import com.asistencia.support.AuthTestHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AsistenciaIntegrationTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setupDefaultClock() {
        fijarReloj("2026-12-28T07:55:00-05:00");
    }

    private void fijarReloj(String isoDateTime) {
        when(clock.getZone()).thenReturn(BOGOTA);
        when(clock.instant()).thenReturn(OffsetDateTime.parse(isoDateTime).toInstant());
    }

    @Test
    void deberiaRegistrarEntradaSinToleranciaValidarCooldownYSecuenciaYSalidaAnticipada() throws Exception {
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");

        // 1. SALIDA sin ENTRADA previa -> 409 Conflict
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SALIDA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isConflict());

        // 2. ENTRADA 1 segundo tarde (08:00:01 vs 08:00:00) -> RETARDO >= 1 min (cero tolerancia!)
        fijarReloj("2026-12-28T08:00:01-05:00");
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENTRADA"))
                .andExpect(jsonPath("$.estadoJornada").value("RETARDO"))
                .andExpect(jsonPath("$.minutosRetardo").value(1));

        // 3. Reintento mismo tipo en 30 segundos -> 409 por enfriamiento de 60s
        fijarReloj("2026-12-28T08:00:31-05:00");
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsStringIgnoringCase("60 segundos")));

        // 4. Supervisor entra puntual (07:55:00) y sale temprano (16:30:00) -> PRESENTE luego SALIDA_ANTICIPADA
        fijarReloj("2026-12-28T07:55:00-05:00");
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoJornada").value("PRESENTE"))
                .andExpect(jsonPath("$.minutosRetardo").value(0));

        fijarReloj("2026-12-28T16:30:00-05:00");
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenSup)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SALIDA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoJornada").value("SALIDA_ANTICIPADA"))
                .andExpect(jsonPath("$.minutosTrabajados").value(515));

        // 5. Mi resumen refleja la jornada y resumen del mes
        mockMvc.perform(get("/api/v1/asistencia/mi-resumen")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jornadaHoy.estado").value("RETARDO"))
                .andExpect(jsonPath("$.turnoVigente.nombre").value("Turno Administrativo"));
    }

    @Test
    void deberiaEjecutarCierreDiarioExcluyendoFestivosYMarcandoIncompletoYAusente() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");

        // Día festivo (2026-12-25 Navidad) -> 0 ausentes
        mockMvc.perform(post("/api/v1/asistencia/cierre-diario?fecha=2026-12-25")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.esFestivo").value(true))
                .andExpect(jsonPath("$.ausentesGenerados").value(0));

        // En 2026-12-29 (martes hábil), EMP-003 marca entrada pero olvida salida; EMP-001 y EMP-002 no marcan
        fijarReloj("2026-12-29T07:50:00-05:00");
        mockMvc.perform(post("/api/v1/marcaciones")
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"origen\":\"WEB\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/asistencia/cierre-diario?fecha=2026-12-29")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.esFestivo").value(false))
                .andExpect(jsonPath("$.incompletosMarcados").value(1))
                .andExpect(jsonPath("$.ausentesGenerados").value(2));
    }

    @Test
    void deberiaRegistrarAjusteAuditadoSinBorrarOriginalYAcotarPanelDiarioPorRol() throws Exception {
        String tokenRrhh = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "rrhh@empresa.com", "Admin123*");
        String tokenSup = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "supervisor@empresa.com", "Admin123*");
        String tokenEmp = AuthTestHelper.loginAndGetToken(mockMvc, objectMapper, "empleado@empresa.com", "Admin123*");

        Long emp3Id = jdbcTemplate.queryForObject("SELECT id FROM empleados WHERE codigo_empleado = 'EMP-003'", Long.class);
        Long asistencia15Id = jdbcTemplate.queryForObject(
                "SELECT id FROM asistencia_diaria WHERE empleado_id = ? AND fecha = DATE '2026-12-15'",
                Long.class, emp3Id
        );
        Integer marcacionesAntes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM marcaciones WHERE asistencia_diaria_id = ?",
                Integer.class, asistencia15Id
        );

        // Motivo < 10 caracteres -> 400 Bad Request
        mockMvc.perform(post("/api/v1/marcaciones/ajustes")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empleadoId": %d,
                                  "fecha": "2026-12-15",
                                  "tipo": "ENTRADA",
                                  "fechaHoraRegistro": "2026-12-15T07:59:00-05:00",
                                  "motivoAjuste": "Corto"
                                }
                                """.formatted(emp3Id)))
                .andExpect(status().isBadRequest());

        // Ajuste de SALIDA en fecha sin ENTRADA previa -> 409 Conflict (no crea PRESENTE corrupto)
        mockMvc.perform(post("/api/v1/marcaciones/ajustes")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empleadoId": %d,
                                  "fecha": "2026-12-30",
                                  "tipo": "SALIDA",
                                  "fechaHoraRegistro": "2026-12-30T17:00:00-05:00",
                                  "motivoAjuste": "Intento invalido de salida sin entrada previa"
                                }
                                """.formatted(emp3Id)))
                .andExpect(status().isConflict());

        // Ajuste válido corrige la entrada del 15-dic (de 08:14:09 RETARDO a 07:59:00 PRESENTE) sin borrar la marcación original
        mockMvc.perform(post("/api/v1/marcaciones/ajustes")
                        .header("Authorization", "Bearer " + tokenRrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empleadoId": %d,
                                  "fecha": "2026-12-15",
                                  "tipo": "ENTRADA",
                                  "fechaHoraRegistro": "2026-12-15T07:59:00-05:00",
                                  "motivoAjuste": "Falla comprobada en red corporativa al iniciar turno"
                                }
                                """.formatted(emp3Id)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PRESENTE"))
                .andExpect(jsonPath("$.minutosRetardo").value(0));

        Integer marcacionesDespues = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM marcaciones WHERE asistencia_diaria_id = ?",
                Integer.class, asistencia15Id
        );
        assertThat(marcacionesDespues).isEqualTo(marcacionesAntes + 1);

        // Panel diario: SUPERVISOR solo ve TEC (EMP-002 y EMP-003), EMPLEADO -> 403
        mockMvc.perform(get("/api/v1/asistencia/panel-diario?fecha=2026-12-22")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros[*].codigoEmpleado", containsInAnyOrder("EMP-002", "EMP-003")));

        mockMvc.perform(get("/api/v1/asistencia/panel-diario?fecha=2026-12-22")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());
    }
}
