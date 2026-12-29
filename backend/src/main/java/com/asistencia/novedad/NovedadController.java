package com.asistencia.novedad;

import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.enums.EstadoNovedad;
import com.asistencia.novedad.dto.ContadoresNovedadResponse;
import com.asistencia.novedad.dto.NovedadResponse;
import com.asistencia.novedad.dto.ResolucionNovedadRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;

@RestController
@RequestMapping("/api/v1/novedades")
@Tag(name = "Novedades", description = "Radicación, soporte documental local (≤ 5 MB) y flujo de aprobación sincronizado con asistencia (RF-15..RF-17)")
@SecurityRequirement(name = "bearerAuth")
public class NovedadController {

    private final NovedadService service;

    public NovedadController(NovedadService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Radicar solicitud de novedad (multipart/form-data)", description = "Acepta soporte opcional/obligatorio en PDF, JPG o PNG hasta 5 MB.")
    public NovedadResponse crear(
            @RequestParam Long tipoNovedadId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
            @RequestParam String motivo,
            @RequestParam(required = false) Long empleadoId,
            @RequestPart(value = "soporte", required = false) MultipartFile soporte,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.crear(tipoNovedadId, fechaInicio, fechaFin, horaInicio, horaFin, motivo, empleadoId, soporte, currentUser);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar novedades filtradas según alcance de rol")
    public Page<NovedadResponse> listar(
            @RequestParam(required = false) EstadoNovedad estado,
            @RequestParam(required = false) Long tipoNovedadId,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return service.listar(estado, tipoNovedadId, departamentoId, q, pageable, currentUser);
    }

    @GetMapping("/contadores")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener conteos de novedades por estado dentro del alcance del usuario")
    public ContadoresNovedadResponse contadores(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.contadores(currentUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar detalle de una novedad")
    public NovedadResponse obtener(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.obtenerPorId(id, currentUser);
    }

    @GetMapping("/{id}/soporte")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Descargar o previsualizar el soporte documental adjunto")
    public ResponseEntity<Resource> descargarSoporte(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {
        var cargado = service.descargarSoporte(id, currentUser);
        return ResponseEntity.ok()
                .contentType(cargado.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + cargado.filename() + "\"")
                .body(cargado.resource());
    }

    @PatchMapping("/{id}/aprobar")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'SUPERVISOR')")
    @Operation(summary = "Aprobar novedad y sincronizar días laborables no festivos a JUSTIFICADO (RF-16, RF-17)")
    public NovedadResponse aprobar(
            @PathVariable Long id,
            @RequestBody(required = false) ResolucionNovedadRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        String comentario = request != null ? request.comentarioResolucion() : null;
        return service.aprobar(id, comentario, currentUser);
    }

    @PatchMapping("/{id}/rechazar")
    @PreAuthorize("hasAnyRole('ADMIN_RRHH', 'SUPERVISOR')")
    @Operation(summary = "Rechazar novedad con comentario obligatorio (RF-16)")
    public NovedadResponse rechazar(
            @PathVariable Long id,
            @RequestBody ResolucionNovedadRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        String comentario = request != null ? request.comentarioResolucion() : null;
        return service.rechazar(id, comentario, currentUser);
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cancelar solicitud propia mientras esté en estado PENDIENTE (RF-16)")
    public NovedadResponse cancelar(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return service.cancelar(id, currentUser);
    }
}
