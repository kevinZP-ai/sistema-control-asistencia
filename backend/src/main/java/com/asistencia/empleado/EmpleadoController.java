package com.asistencia.empleado;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.empleado.dto.EmpleadoCreateRequest;
import com.asistencia.empleado.dto.EmpleadoResponse;
import com.asistencia.empleado.dto.EmpleadoUpdateRequest;
import com.asistencia.empleado.dto.InactivarEmpleadoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/empleados")
@Tag(name = "Empleados", description = "Maestro de empleados, búsqueda y borrado lógico con preservación histórica (RF-04)")
@SecurityRequirement(name = "bearerAuth")
public class EmpleadoController {

    private final EmpleadoService service;

    public EmpleadoController(EmpleadoService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Listar y buscar empleados", description = "Filtra por texto (nombre, apellido, documento o código), departamento y estado. SUPERVISOR queda acotado a sus departamentos.")
    public Page<EmpleadoResponse> buscar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) EstadoEmpleado estado,
            @PageableDefault(size = 20, sort = "apellidos") Pageable pageable,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.buscar(q, departamentoId, estado, pageable, currentUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Consultar empleado por ID")
    public EmpleadoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.obtenerPorId(id, currentUser);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Crear empleado y cuenta de usuario vinculada")
    public EmpleadoResponse crear(@Valid @RequestBody EmpleadoCreateRequest request,
                                  @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.crear(request, currentUser);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Actualizar datos del empleado")
    public EmpleadoResponse actualizar(@PathVariable Long id,
                                       @Valid @RequestBody EmpleadoUpdateRequest request,
                                       @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.actualizar(id, request, currentUser);
    }

    @PatchMapping("/{id}/inactivar")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Inactivar empleado (borrado lógico)", description = "Registra fecha_retiro, bloquea la cuenta de usuario asociada y conserva íntegro el historial.")
    public EmpleadoResponse inactivar(@PathVariable Long id,
                                      @Valid @RequestBody InactivarEmpleadoRequest request,
                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.inactivar(id, request, currentUser);
    }
}
