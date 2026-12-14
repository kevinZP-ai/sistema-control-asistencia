package com.asistencia.turno.dto;

import com.asistencia.turno.Turno;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public record TurnoResponse(
        Long id,
        String nombre,
        LocalTime horaEntrada,
        LocalTime horaSalida,
        List<Integer> diasLaborables,
        boolean activo,
        OffsetDateTime creadoEn
) {
    public static TurnoResponse from(Turno turno) {
        List<Integer> diasOrdenados = turno.getDiasLaborables().stream()
                .map(Short::intValue)
                .sorted()
                .toList();
        return new TurnoResponse(
                turno.getId(),
                turno.getNombre(),
                turno.getHoraEntrada(),
                turno.getHoraSalida(),
                diasOrdenados,
                turno.isActivo(),
                turno.getCreadoEn()
        );
    }
}
