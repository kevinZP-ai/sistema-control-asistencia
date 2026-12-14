package com.asistencia.turno.dto;

import com.asistencia.turno.EmpleadoTurno;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EmpleadoTurnoResponse(
        Long id,
        Long empleadoId,
        Long turnoId,
        String turnoNombre,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Long asignadoPorId,
        OffsetDateTime creadoEn
) {
    public static EmpleadoTurnoResponse from(EmpleadoTurno et) {
        return new EmpleadoTurnoResponse(
                et.getId(),
                et.getEmpleado().getId(),
                et.getTurno().getId(),
                et.getTurno().getNombre(),
                et.getFechaInicio(),
                et.getFechaFin(),
                et.getAsignadoPor().getId(),
                et.getCreadoEn()
        );
    }
}
