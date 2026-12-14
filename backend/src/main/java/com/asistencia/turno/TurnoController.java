package com.asistencia.turno;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.turno.dto.AsignarTurnoRequest;
import com.asistencia.turno.dto.EmpleadoTurnoResponse;
import com.asistencia.turno.dto.TurnoRequest;
import com.asistencia.turno.dto.TurnoResponse;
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
@Tag(name = "Turnos", description = "Gestión de turnos sin tolerancia (RF-05) y asignación histórica por empleado (RF-06)")
@SecurityRequirement(name = "bearerAuth")
public class TurnoController {

    private final TurnoService service;

    public TurnoController(TurnoService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/turnos")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar turnos laborales")
    public List<TurnoResponse> listar(@RequestParam(defaultValue = "false") boolean soloActivos) {
        return service.listar(soloActivos);
    }

    @GetMapping("/api/v1/turnos/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar turno por ID")
    public TurnoResponse obtener(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    @PostMapping("/api/v1/turnos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Crear turno diurno sin tolerancia", description = "Requiere horaSalida > horaEntrada y al menos un día laborable (1=Lunes .. 7=Domingo).")
    public TurnoResponse crear(@Valid @RequestBody TurnoRequest request,
                               @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.crear(request, currentUser);
    }

    @PutMapping("/api/v1/turnos/{id}")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Actualizar turno laboral")
    public TurnoResponse actualizar(@PathVariable Long id,
                                    @Valid @RequestBody TurnoRequest request,
                                    @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.actualizar(id, request, currentUser);
    }

    @PatchMapping("/api/v1/turnos/{id}/inactivar")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Inactivar turno laboral")
    public TurnoResponse inactivar(@PathVariable Long id,
                                   @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.inactivar(id, currentUser);
    }

    @GetMapping("/api/v1/empleados/{empleadoId}/turnos")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar historial de asignaciones de turno de un empleado (RF-06)")
    public List<EmpleadoTurnoResponse> historial(@PathVariable Long empleadoId,
                                                 @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.historialPorEmpleado(empleadoId, currentUser);
    }

    @PostMapping("/api/v1/empleados/{empleadoId}/turnos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Asignar turno con cierre automático de vigencia anterior y protección anti-solapamiento (RF-06)")
    public EmpleadoTurnoResponse asignar(@PathVariable Long empleadoId,
                                         @Valid @RequestBody AsignarTurnoRequest request,
                                         @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.asignarTurno(empleadoId, request, currentUser);
    }
}
