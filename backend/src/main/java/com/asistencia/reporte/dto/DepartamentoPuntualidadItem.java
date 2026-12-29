package com.asistencia.reporte.dto;

public record DepartamentoPuntualidadItem(
        Long departamentoId,
        String departamentoNombre,
        long entradasATiempo,
        long retardos,
        long ausencias,
        double porcentajePuntualidad,
        double porcentajeRetardos
) {}
