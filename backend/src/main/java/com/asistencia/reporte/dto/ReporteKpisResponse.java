package com.asistencia.reporte.dto;

import java.util.Map;

public record ReporteKpisResponse(
        long jornadasEsperadas,
        long entradasATiempo,
        long totalPresentes,
        long totalRetardos,
        long totalAusencias,
        long totalJustificados,
        long totalIncompletos,
        long totalSalidasAnticipadas,
        double porcentajePuntualidad,
        double tasaAusentismo,
        long totalNovedadesAprobadas,
        Map<String, Long> novedadesAprobadasPorTipo
) {}
