package com.asistencia.novedad.dto;

public record ContadoresNovedadResponse(
        long pendientes,
        long aprobadas,
        long rechazadas,
        long canceladas
) {}
