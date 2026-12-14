package com.asistencia.tiponovedad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TipoNovedadRequest(
        @NotBlank(message = "El código del tipo de novedad es obligatorio")
        @Size(max = 40, message = "El código no debe exceder 40 caracteres")
        String codigo,

        @NotBlank(message = "El nombre del tipo de novedad es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String nombre,

        String descripcion,
        Boolean justificaAusencia,
        Boolean esRemunerada,
        Boolean requiereSoporte,
        Boolean requiereAprobacion
) {}
