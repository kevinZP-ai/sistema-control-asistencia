package com.asistencia.asistencia.dto;

import com.asistencia.turno.dto.TurnoResponse;

import java.util.List;

public record MiResumenAsistenciaResponse(
        Long empleadoId,
        String codigoEmpleado,
        String nombreCompleto,
        String cargo,
        String departamentoNombre,
        TurnoResponse turnoVigente,
        boolean hoyEsLaborable,
        boolean hoyEsFestivo,
        String nombreFestivoHoy,
        AsistenciaDiariaResponse jornadaHoy,
        long cooldownEntradaRestanteSegundos,
        long cooldownSalidaRestanteSegundos,
        ResumenMesDto resumenMes,
        List<AsistenciaDiariaResponse> ultimasJornadas
) {
    public record ResumenMesDto(
            int anio,
            int mes,
            long diasAsistidos,
            long retardos,
            long ausencias,
            long novedadesAprobadas
    ) {}
}
