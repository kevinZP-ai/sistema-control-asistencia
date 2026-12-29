package com.asistencia.novedad.dto;

import com.asistencia.common.enums.EstadoNovedad;
import com.asistencia.novedad.Novedad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

public record NovedadResponse(
        Long id,
        Long empleadoId,
        Long solicitanteUsuarioId,
        String codigoEmpleado,
        String empleadoNombre,
        Long departamentoId,
        String departamentoNombre,
        Long tipoNovedadId,
        String tipoNovedadCodigo,
        String tipoNovedadNombre,
        boolean justificaAusencia,
        boolean esRemunerada,
        boolean requiereSoporte,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        LocalTime horaInicio,
        LocalTime horaFin,
        String motivo,
        boolean tieneSoporte,
        String nombreSoporte,
        EstadoNovedad estado,
        Long aprobadorId,
        String aprobadorEmail,
        OffsetDateTime fechaResolucion,
        String comentarioResolucion
) {
    public static NovedadResponse from(Novedad n) {
        var emp = n.getEmpleado();
        var dep = emp.getDepartamento();
        var tipo = n.getTipoNovedad();
        var apr = n.getAprobador();
        return new NovedadResponse(
                n.getId(),
                emp.getId(),
                emp.getUsuario() != null ? emp.getUsuario().getId() : null,
                emp.getCodigoEmpleado(),
                emp.getNombres() + " " + emp.getApellidos(),
                dep.getId(),
                dep.getNombre(),
                tipo.getId(),
                tipo.getCodigo(),
                tipo.getNombre(),
                tipo.isJustificaAusencia(),
                tipo.isEsRemunerada(),
                tipo.isRequiereSoporte(),
                n.getFechaInicio(),
                n.getFechaFin(),
                n.getHoraInicio(),
                n.getHoraFin(),
                n.getMotivo(),
                n.getUrlSoporte() != null && !n.getUrlSoporte().isBlank(),
                n.getUrlSoporte(),
                n.getEstado(),
                apr != null ? apr.getId() : null,
                apr != null ? apr.getEmail() : null,
                n.getFechaResolucion(),
                n.getComentarioResolucion()
        );
    }
}
