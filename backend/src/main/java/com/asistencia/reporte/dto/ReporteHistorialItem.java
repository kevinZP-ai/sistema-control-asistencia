package com.asistencia.reporte.dto;

import com.asistencia.reporte.ReporteGenerado;

import java.time.OffsetDateTime;

public record ReporteHistorialItem(
        Long id,
        String solicitadoPorEmail,
        String departamentoNombre,
        String tipoReporte,
        String formato,
        boolean generadoConIa,
        String promptUsuario,
        String resumenIa,
        String modeloIa,
        String estado,
        OffsetDateTime creadoEn
) {
    public static ReporteHistorialItem from(ReporteGenerado r) {
        return new ReporteHistorialItem(
                r.getId(),
                r.getSolicitadoPor().getEmail(),
                r.getDepartamento() != null ? r.getDepartamento().getNombre() : "Todos",
                r.getTipoReporte(),
                r.getFormato(),
                r.isGeneradoConIa(),
                r.getPromptUsuario(),
                r.getResumenIa(),
                r.getModeloIa(),
                r.getEstado(),
                r.getCreadoEn()
        );
    }
}
