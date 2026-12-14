package com.asistencia.festivo;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.festivo.dto.DiaFestivoRequest;
import com.asistencia.festivo.dto.DiaFestivoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/dias-festivos")
@Tag(name = "Días Festivos", description = "Calendario de días festivos excluidos del cómputo automático de ausencias (RF-07)")
@SecurityRequirement(name = "bearerAuth")
public class DiaFestivoController {

    private final DiaFestivoService service;

    public DiaFestivoController(DiaFestivoService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar días festivos", description = "Permite filtrar opcionalmente por año calendario y solo activos.")
    public List<DiaFestivoResponse> listar(@RequestParam(required = false) Integer anio,
                                           @RequestParam(defaultValue = "false") boolean soloActivos) {
        return service.listar(anio, soloActivos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar día festivo por ID")
    public DiaFestivoResponse obtener(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Registrar día festivo")
    public DiaFestivoResponse crear(@Valid @RequestBody DiaFestivoRequest request,
                                    @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.crear(request, currentUser);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Actualizar día festivo")
    public DiaFestivoResponse actualizar(@PathVariable Long id,
                                         @Valid @RequestBody DiaFestivoRequest request,
                                         @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.actualizar(id, request, currentUser);
    }

    @PatchMapping("/{id}/inactivar")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Inactivar día festivo")
    public DiaFestivoResponse inactivar(@PathVariable Long id,
                                        @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.inactivar(id, currentUser);
    }
}
