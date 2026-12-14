package com.asistencia.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void resetLockoutState() {
        jdbcTemplate.update(
                "UPDATE usuarios SET intentos_fallidos = 0, bloqueado_hasta = NULL, activo = TRUE " +
                "WHERE email IN ('admin.ti@empresa.com', 'rrhh@empresa.com', 'supervisor@empresa.com', 'empleado@empresa.com')"
        );
    }

    @Test
    void deberiaAutenticarUsuarioValidoRegistrarUltimoAccesoYConsultarMe() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rrhh@empresa.com\",\"password\":\"Admin123*\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.usuario.email").value("rrhh@empresa.com"))
                .andExpect(jsonPath("$.usuario.rol").value("ADMIN_RRHH"))
                .andReturn();

        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = json.get("accessToken").asText();

        var ultimoAcceso = jdbcTemplate.queryForObject(
                "SELECT ultimo_acceso FROM usuarios WHERE email = 'rrhh@empresa.com'",
                Object.class
        );
        assertThat(ultimoAcceso).isNotNull();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("rrhh@empresa.com"))
                .andExpect(jsonPath("$.rol").value("ADMIN_RRHH"));
    }

    @Test
    void deberiaRetornar401JsonSinTokenEnRutaProtegida() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void deberiaBloquearCuentaPor15MinutosTras5IntentosFallidosConsecutivos() throws Exception {
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"empleado@empresa.com\",\"password\":\"ClaveMala!\"}"))
                    .andExpect(status().isUnauthorized());
        }

        // Sexto intento antes de 15 minutos, incluso con contraseña correcta, debe devolver 423 Locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empleado@empresa.com\",\"password\":\"Admin123*\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.status").value(423));
    }

    @Test
    void deberiaReiniciarIntentosAlExpirarBloqueoYNoRebloquearConUnSoloFallo() throws Exception {
        jdbcTemplate.update(
                "UPDATE usuarios SET intentos_fallidos = 5, bloqueado_hasta = NOW() - INTERVAL '1 minute' " +
                "WHERE email = 'empleado@empresa.com'"
        );

        // Un fallo tras expirar el bloqueo debe contar como intento 1 y devolver 401 (no re-bloquear)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empleado@empresa.com\",\"password\":\"ClaveMala!\"}"))
                .andExpect(status().isUnauthorized());

        Integer intentos = jdbcTemplate.queryForObject(
                "SELECT intentos_fallidos FROM usuarios WHERE email = 'empleado@empresa.com'", Integer.class);
        Object bloqueadoHasta = jdbcTemplate.queryForObject(
                "SELECT bloqueado_hasta FROM usuarios WHERE email = 'empleado@empresa.com'", Object.class);
        assertThat(intentos).isEqualTo(1);
        assertThat(bloqueadoHasta).isNull();

        // El siguiente intento con contraseña válida debe autenticarse sin problema
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empleado@empresa.com\",\"password\":\"Admin123*\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deberiaRechazarJwtPreviamenteEmitidoTrasDesactivarCuenta() throws Exception {
        String tokenEmp = obtenerToken("empleado@empresa.com", "Admin123*");
        jdbcTemplate.update("UPDATE usuarios SET activo = FALSE WHERE email = 'empleado@empresa.com'");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deberiaAplicarRbacEnAuditoriaSoloParaAdminSistema() throws Exception {
        String tokenTi = obtenerToken("admin.ti@empresa.com", "Admin123*");
        String tokenRrhh = obtenerToken("rrhh@empresa.com", "Admin123*");
        String tokenEmp = obtenerToken("empleado@empresa.com", "Admin123*");

        mockMvc.perform(get("/api/v1/auditoria")
                        .header("Authorization", "Bearer " + tokenTi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mockMvc.perform(get("/api/v1/auditoria")
                        .header("Authorization", "Bearer " + tokenRrhh))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/auditoria")
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    private String obtenerToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
