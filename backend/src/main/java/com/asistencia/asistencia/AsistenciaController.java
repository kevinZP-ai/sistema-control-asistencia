package com.asistencia.asistencia;

import com.asistencia.asistencia.dto.*;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.enums.EstadoAsistencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@Tag(name = "Marcaciones y Asistencia", description = "Registro de entrada/salida con hora oficial, panel diario, cierres y ajustes auditados (RF-08..RF-13)")
@SecurityRequirement(name = "bearerAuth")
public class AsistenciaController {

    private final AsistenciaService service;

    public AsistenciaController(AsistenciaService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/marcaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Registrar entrada o salida oficial", description = "Toma la fecha y hora exacta del servidor, aplica 0 tolerancia y enfriamiento de 60s.")
    public MarcacionResponse registrarMarcacion(
            @Valid @RequestBody RegistrarMarcacionRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.registrarMarcacion(request, currentUser);
    }

    @PostMapping("/api/v1/marcaciones/ajustes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_RRHH')")
    @Operation(summary = "Registrar ajuste auditado de marcación (RF-13)", description = "Agrega una marcación correctiva sin eliminar el registro original y recalcula la jornada.")
    public AsistenciaDiariaResponse registrarAjuste(
            @Valid @RequestBody AjusteMarcacionRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.registrarAjuste(request, currentUser);
    }

    @GetMapping("/api/v1/asistencia/mi-resumen")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar resumen mensual y estado del día del empleado autenticado")
    public MiResumenAsistenciaResponse miResumen(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.obtenerMiResumen(currentUser);
    }

    @GetMapping("/api/v1/asistencia/mi-historial")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar historial personal de jornadas con fecha y hora exacta")
    public Page<AsistenciaDiariaResponse> miHistorial(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.obtenerMiHistorial(desde, hasta, pageable, currentUser);
    }

    @GetMapping("/api/v1/asistencia/panel-diario")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Consultar tablero diario de asistencia y KPIs (RF-12)")
    public PanelDiarioResponse panelDiario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) EstadoAsistencia estado,
            @RequestParam(required = false) String q,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.obtenerPanelDiario(fecha, departamentoId, estado, q, currentUser);
    }

    @GetMapping("/api/v1/asistencia/{id}/marcaciones")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar bitácora inmutable de marcaciones de una jornada")
    public List<MarcacionResponse> marcacionesDeJornada(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.listarMarcacionesDeJornada(id, currentUser);
    }

    @PostMapping("/api/v1/asistencia/cierre-diario")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA')")
    @Operation(summary = "Ejecutar cierre diario de ausencias e incompletos (RF-11)", description = "Excluye días festivos activos y marca jornadas sin salida como INCOMPLETO.")
    public CierreDiarioResponse cierreDiario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.ejecutarCierreDiario(fecha, currentUser);
    }
}
