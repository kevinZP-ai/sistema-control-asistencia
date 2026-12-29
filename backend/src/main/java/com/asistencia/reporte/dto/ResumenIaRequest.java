package com.asistencia.reporte.dto;

import com.asistencia.common.enums.TipoReporte;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ResumenIaRequest(
        LocalDate desde,
        LocalDate hasta,
        Long departamentoId,
        Long empleadoId,
        TipoReporte tipoReporte,
        @Size(max = 500, message = "La consulta de IA no debe exceder 500 caracteres")
        String promptUsuario
) {}
