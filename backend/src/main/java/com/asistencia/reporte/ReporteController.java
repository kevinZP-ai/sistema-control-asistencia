package com.asistencia.reporte;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.common.enums.TipoReporte;
import com.asistencia.reporte.dto.ReporteAnalisisResponse;
import com.asistencia.reporte.dto.ReporteHistorialItem;
import com.asistencia.reporte.dto.ResumenIaRequest;
import com.asistencia.reporte.dto.ResumenIaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes e IA", description = "Reportes filtrables, KPIs verificados, exportación CSV/PDF y asistente ejecutivo IA local (RF-18..RF-22)")
@SecurityRequirement(name = "bearerAuth")
public class ReporteController {

    private final ReporteService service;

    public ReporteController(ReporteService service) {
        this.service = service;
    }

    @GetMapping("/analisis")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Generar análisis operativo con KPIs, desglose por departamento y tendencia semanal (RF-18, RF-19)")
    public ReporteAnalisisResponse analizar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam(defaultValue = "ASISTENCIA") TipoReporte tipoReporte,
            @RequestParam(required = false) EstadoAsistencia estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.analizar(desde, hasta, departamentoId, empleadoId, tipoReporte, estado, page, size, currentUser);
    }

    @GetMapping("/exportar/csv")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Exportar reporte filtrado en CSV UTF-8 con BOM compatible con Excel (RF-20)")
    public ResponseEntity<byte[]> exportarCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam(defaultValue = "ASISTENCIA") TipoReporte tipoReporte,
            @RequestParam(required = false) EstadoAsistencia estado,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        byte[] csv = service.exportarCsv(desde, hasta, departamentoId, empleadoId, tipoReporte, estado, currentUser);
        String filename = "reporte-" + tipoReporte.name().toLowerCase() + ".csv";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(csv);
    }

    @GetMapping("/exportar/pdf")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Exportar reporte filtrado en PDF corporativo con KPIs y tabla detallada (RF-20)")
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam(defaultValue = "ASISTENCIA") TipoReporte tipoReporte,
            @RequestParam(required = false) EstadoAsistencia estado,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        byte[] pdf = service.exportarPdf(desde, hasta, departamentoId, empleadoId, tipoReporte, estado, currentUser);
        String filename = "reporte-" + tipoReporte.name().toLowerCase() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @PostMapping("/resumen-ia")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Generar resumen ejecutivo de solo lectura con IA local Ollama y degradación elegante (RF-21)")
    public ResumenIaResponse resumenIa(
            @Valid @RequestBody ResumenIaRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.generarResumenIa(request, currentUser);
    }

    @GetMapping("/historial")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR')")
    @Operation(summary = "Consultar historial paginado de reportes exportados y resúmenes IA (RF-22)")
    public Page<ReporteHistorialItem> historial(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.listarHistorial(pageable, currentUser);
    }
}
