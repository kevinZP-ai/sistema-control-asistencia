package com.asistencia.empleado.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record InactivarEmpleadoRequest(
        @NotNull(message = "La fecha de retiro es obligatoria.")
        LocalDate fechaRetiro
) {}
