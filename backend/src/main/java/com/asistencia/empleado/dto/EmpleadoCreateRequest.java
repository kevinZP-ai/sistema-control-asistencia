package com.asistencia.empleado.dto;

import com.asistencia.common.enums.RolUsuario;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record EmpleadoCreateRequest(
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
        LocalDate fechaIngreso,

        @NotBlank(message = "El correo corporativo es obligatorio.")
        @Email(message = "El formato del correo no es válido.")
        @Size(max = 150)
        String email,

        @NotBlank(message = "La contraseña inicial es obligatoria.")
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres.")
        String password,

        @NotNull(message = "El rol de usuario es obligatorio.")
        RolUsuario rol
) {}
