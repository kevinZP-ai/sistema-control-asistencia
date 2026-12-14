package com.asistencia.turno.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AsignarTurnoRequest(
        @NotNull(message = "El ID del turno es obligatorio")
        Long turnoId,

        @NotNull(message = "La fecha de inicio de vigencia es obligatoria")
        LocalDate fechaInicio,

        LocalDate fechaFin
) {}
