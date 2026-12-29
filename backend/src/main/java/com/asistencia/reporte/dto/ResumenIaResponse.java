package com.asistencia.reporte.dto;

import java.time.OffsetDateTime;

public record ResumenIaResponse(
        Long reporteId,
        String resumenIa,
        String modeloIa,
        boolean iaLlmDisponible,
        ReporteKpisResponse kpis,
        OffsetDateTime generadoEn
) {}
