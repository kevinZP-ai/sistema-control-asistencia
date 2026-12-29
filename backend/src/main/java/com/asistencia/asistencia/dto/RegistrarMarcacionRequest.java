package com.asistencia.asistencia.dto;

import com.asistencia.common.enums.TipoMarcacion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistrarMarcacionRequest(
        @NotNull(message = "El tipo de marcación (ENTRADA o SALIDA) es obligatorio")
        TipoMarcacion tipo,

        @Size(max = 40, message = "El origen no debe exceder 40 caracteres")
        String origen
) {}
