package com.asistencia.reporte.dto;

public record TendenciaSemanalItem(
        String etiqueta,
        long jornadasEsperadas,
        long ausencias,
        double tasaAusentismo
) {}
