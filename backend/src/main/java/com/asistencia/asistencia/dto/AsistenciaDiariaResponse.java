package com.asistencia.asistencia.dto;

import com.asistencia.asistencia.AsistenciaDiaria;
import com.asistencia.common.enums.EstadoAsistencia;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

public record AsistenciaDiariaResponse(
        Long id,
        Long empleadoId,
        String codigoEmpleado,
        String nombreCompleto,
        String cargo,
        Long departamentoId,
        String departamentoNombre,
        LocalDate fecha,
        Long turnoId,
        String turnoNombre,
        LocalTime horaEntradaTurno,
        LocalTime horaSalidaTurno,
        OffsetDateTime fechaHoraEntrada,
        OffsetDateTime fechaHoraSalida,
        int minutosRetardo,
        int minutosTrabajados,
        EstadoAsistencia estado,
        Long novedadId,
        String observaciones
) {
    public static AsistenciaDiariaResponse from(AsistenciaDiaria a) {
        var emp = a.getEmpleado();
        var dep = emp.getDepartamento();
        var turno = a.getTurno();
        return new AsistenciaDiariaResponse(
                a.getId(),
                emp.getId(),
                emp.getCodigoEmpleado(),
                emp.getNombres() + " " + emp.getApellidos(),
                emp.getCargo(),
                dep.getId(),
                dep.getNombre(),
                a.getFecha(),
                turno.getId(),
                turno.getNombre(),
                turno.getHoraEntrada(),
                turno.getHoraSalida(),
                a.getFechaHoraEntrada(),
                a.getFechaHoraSalida(),
                a.getMinutosRetardo(),
                a.getMinutosTrabajados(),
                a.getEstado(),
                a.getNovedadId(),
                a.getObservaciones()
        );
    }
}
