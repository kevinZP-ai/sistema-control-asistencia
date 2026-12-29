package com.asistencia.asistencia.dto;

import com.asistencia.common.enums.EstadoAsistencia;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public record PanelDiarioResponse(
        LocalDate fecha,
        boolean esFestivo,
        String nombreFestivo,
        int plantillaActiva,
        long presentes,
        long retardos,
        long ausentes,
        long justificados,
        long incompletos,
        long salidasAnticipadas,
        long sinRegistro,
        double puntualidadPorcentaje,
        long novedadesPendientes,
        List<PanelDiarioRegistroItem> registros
) {
    public record PanelDiarioRegistroItem(
            Long asistenciaId,
            Long empleadoId,
            String codigoEmpleado,
            String nombreCompleto,
            String cargo,
            Long departamentoId,
            String departamentoNombre,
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
    ) {}
}
