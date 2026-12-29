package com.asistencia.asistencia.dto;

import com.asistencia.common.enums.TipoMarcacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record AjusteMarcacionRequest(
        @NotNull(message = "El ID del empleado es obligatorio")
        Long empleadoId,

        @NotNull(message = "La fecha de la jornada es obligatoria")
        LocalDate fecha,

        @NotNull(message = "El tipo de marcación (ENTRADA o SALIDA) es obligatorio")
        TipoMarcacion tipo,

        @NotNull(message = "La fecha y hora exacta del ajuste es obligatoria")
        OffsetDateTime fechaHoraRegistro,

        @NotBlank(message = "El motivo del ajuste es obligatorio")
        @Size(min = 10, max = 500, message = "El motivo del ajuste debe tener al menos 10 caracteres")
        String motivoAjuste,

        Long marcacionCorregidaId
) {}
