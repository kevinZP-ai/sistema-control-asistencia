package com.asistencia.tiponovedad;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.tiponovedad.dto.TipoNovedadRequest;
import com.asistencia.tiponovedad.dto.TipoNovedadResponse;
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
@RequestMapping("/api/v1/tipos-novedad")
@Tag(name = "Tipos de Novedad", description = "Catálogo maestro de tipos de novedad y justificación (RF-14)")
@SecurityRequirement(name = "bearerAuth")
public class TipoNovedadController {

    private final TipoNovedadService service;

    public TipoNovedadController(TipoNovedadService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar tipos de novedad", description = "Accesible para todos los roles autenticados; soporta filtro soloActivos=true.")
    public List<TipoNovedadResponse> listar(@RequestParam(defaultValue = "false") boolean soloActivos) {
        return service.listar(soloActivos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar tipo de novedad por ID")
    public TipoNovedadResponse obtener(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Crear tipo de novedad")
    public TipoNovedadResponse crear(@Valid @RequestBody TipoNovedadRequest request,
                                     @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.crear(request, currentUser);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Actualizar tipo de novedad")
    public TipoNovedadResponse actualizar(@PathVariable Long id,
                                          @Valid @RequestBody TipoNovedadRequest request,
                                          @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.actualizar(id, request, currentUser);
    }

    @PatchMapping("/{id}/inactivar")
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Inactivar tipo de novedad")
    public TipoNovedadResponse inactivar(@PathVariable Long id,
                                         @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.inactivar(id, currentUser);
    }
}
