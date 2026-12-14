package com.asistencia.auditoria;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuditoriaServiceIntegrationTest {

    @Autowired
    private AuditoriaService auditoriaService;

    @Test
    void deberiaRegistrarYConsultarEventoEnJsonb() {
        AuditoriaEvento guardado = auditoriaService.registrar(
                null,
                "TURNOS",
                99L,
                "CREAR",
                null,
                Map.of("nombre", "Turno Prueba")
        );

        assertThat(guardado.getId()).isNotNull();
        assertThat(guardado.getCreadoEn()).isNotNull();

        var pagina = auditoriaService.listar("TURNOS", PageRequest.of(0, 10));
        assertThat(pagina.getContent())
                .anySatisfy(item -> {
                    assertThat(item.id()).isEqualTo(guardado.getId());
                    assertThat(item.datosNuevos()).contains("Turno Prueba");
                });
    }
}
