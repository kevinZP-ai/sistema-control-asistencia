package com.asistencia.asistencia.dto;

import com.asistencia.asistencia.AsistenciaDiaria;
import com.asistencia.asistencia.Marcacion;
import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.common.enums.TipoMarcacion;

import java.time.OffsetDateTime;

public record MarcacionResponse(
        Long id,
        Long asistenciaDiariaId,
        TipoMarcacion tipo,
        OffsetDateTime fechaHoraRegistro,
        String origen,
        String ipOrigen,
        boolean esAjuste,
        Long marcacionCorregidaId,
        Long registradoPorId,
        String registradoPorEmail,
        String motivoAjuste,
        EstadoAsistencia estadoJornada,
        int minutosRetardo,
        int minutosTrabajados
) {
    public static MarcacionResponse from(Marcacion m, AsistenciaDiaria a) {
        return new MarcacionResponse(
                m.getId(),
                a.getId(),
                m.getTipo(),
                m.getFechaHoraRegistro(),
                m.getOrigen(),
                m.getIpOrigen(),
                m.isEsAjuste(),
                m.getMarcacionCorregidaId(),
                m.getRegistradoPor().getId(),
                m.getRegistradoPor().getEmail(),
                m.getMotivoAjuste(),
                a.getEstado(),
                a.getMinutosRetardo(),
                a.getMinutosTrabajados()
        );
    }
}
