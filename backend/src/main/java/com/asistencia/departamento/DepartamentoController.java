package com.asistencia.departamento;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.departamento.dto.AsignarSupervisorRequest;
import com.asistencia.departamento.dto.DepartamentoRequest;
import com.asistencia.departamento.dto.DepartamentoResponse;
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
@RequestMapping("/api/v1/departamentos")
@Tag(name = "Departamentos", description = "Gestión de departamentos y asignación de supervisores (RF-03)")
@SecurityRequirement(name = "bearerAuth")
public class DepartamentoController {

    private final DepartamentoService service;

    public DepartamentoController(DepartamentoService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Listar departamentos", description = "ADMIN_RRHH ve todos; SUPERVISOR ve únicamente los departamentos bajo su supervisión.")
    public List<DepartamentoResponse> listar(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.listar(currentUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Consultar departamento por ID")
    public DepartamentoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.obtenerPorId(id, currentUser);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Crear departamento")
    public DepartamentoResponse crear(@Valid @RequestBody DepartamentoRequest request,
                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.crear(request, currentUser);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Actualizar departamento")
    public DepartamentoResponse actualizar(@PathVariable Long id,
                                           @Valid @RequestBody DepartamentoRequest request,
                                           @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.actualizar(id, request, currentUser);
    }

    @PatchMapping("/{id}/supervisor")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Asignar o remover supervisor del departamento")
    public DepartamentoResponse asignarSupervisor(@PathVariable Long id,
                                                  @RequestBody AsignarSupervisorRequest request,
                                                  @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.asignarSupervisor(id, request.supervisorId(), currentUser);
    }

    @PatchMapping("/{id}/inactivar")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Inactivar departamento", description = "Requiere que el departamento no tenga empleados activos vinculados.")
    public DepartamentoResponse inactivar(@PathVariable Long id,
                                          @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.inactivar(id, currentUser);
    }
}
