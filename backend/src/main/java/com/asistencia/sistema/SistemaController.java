package com.asistencia.sistema;

import com.asistencia.festivo.DiaFestivo;
import com.asistencia.festivo.DiaFestivoRepository;
import com.asistencia.sistema.dto.HoraOficialResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/sistema")
@Tag(name = "Sistema", description = "Hora oficial del servidor y estado operativo")
@SecurityRequirement(name = "bearerAuth")
public class SistemaController {

    private final Clock clock;
    private final DiaFestivoRepository diaFestivoRepository;

    public SistemaController(Clock clock, DiaFestivoRepository diaFestivoRepository) {
        this.clock = clock;
        this.diaFestivoRepository = diaFestivoRepository;
    }

    @GetMapping("/hora-oficial")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar fecha y hora exacta oficial del servidor",
            description = "Fuente única de tiempo para sincronización visual del reloj y validación de días festivos.")
    public HoraOficialResponse horaOficial() {
        OffsetDateTime ahora = OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        LocalDate hoy = ahora.toLocalDate();
        Optional<DiaFestivo> festivoOpt = diaFestivoRepository.findByFechaAndActivoTrue(hoy);
        return new HoraOficialResponse(
                ahora,
                hoy,
                ahora.toLocalTime(),
                clock.getZone().getId(),
                festivoOpt.isPresent(),
                festivoOpt.map(DiaFestivo::getNombre).orElse(null)
        );
    }
}
