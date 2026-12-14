package com.asistencia.empleado.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmpleadoUpdateRequest(
        @NotNull(message = "El departamento es obligatorio.")
        Long departamentoId,

        @NotBlank(message = "El código de empleado es obligatorio.")
        @Size(max = 40)
        String codigoEmpleado,

        @NotBlank(message = "El documento de identidad es obligatorio.")
        @Size(max = 40)
        String documentoIdentidad,

        @NotBlank(message = "Los nombres son obligatorios.")
        @Size(max = 100)
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100)
        String apellidos,

        @NotBlank(message = "El cargo es obligatorio.")
        @Size(max = 120)
        String cargo,

        @Size(max = 30)
        String telefono,

        @NotNull(message = "La fecha de ingreso es obligatoria.")
        LocalDate fechaIngreso
) {}
