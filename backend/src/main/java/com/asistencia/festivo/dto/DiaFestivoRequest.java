package com.asistencia.festivo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DiaFestivoRequest(
        @NotNull(message = "La fecha del día festivo es obligatoria")
        LocalDate fecha,

        @NotBlank(message = "El nombre del día festivo es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String nombre,

        String descripcion
) {}
