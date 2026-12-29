package com.asistencia.reporte.dto;

import com.asistencia.common.enums.EstadoAsistencia;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ReporteDetalleItem(
        Long asistenciaId,
        Long empleadoId,
        String codigoEmpleado,
        String empleadoNombre,
        String departamentoNombre,
        LocalDate fecha,
        String turnoNombre,
        OffsetDateTime fechaHoraEntrada,
        OffsetDateTime fechaHoraSalida,
        int minutosRetardo,
        int minutosTrabajados,
        EstadoAsistencia estado,
        String tipoNovedadNombre,
        String observaciones
) {}
