package com.asistencia.turno.dto;

import jakarta.validation.constraints.*;

import java.time.LocalTime;
import java.util.List;

public record TurnoRequest(
        @NotBlank(message = "El nombre del turno es obligatorio")
        @Size(max = 100, message = "El nombre no debe exceder 100 caracteres")
        String nombre,

        @NotNull(message = "La hora de entrada es obligatoria")
        LocalTime horaEntrada,

        @NotNull(message = "La hora de salida es obligatoria")
        LocalTime horaSalida,

        @NotEmpty(message = "Debe especificar al menos un día laborable (1=Lunes .. 7=Domingo)")
        List<@NotNull @Min(1) @Max(7) Integer> diasLaborables
) {}
