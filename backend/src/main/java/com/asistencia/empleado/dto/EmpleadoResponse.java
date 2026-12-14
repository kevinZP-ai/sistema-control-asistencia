package com.asistencia.empleado.dto;

import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.empleado.Empleado;

import java.time.LocalDate;

public record EmpleadoResponse(
        Long id,
        Long usuarioId,
        String email,
        RolUsuario rol,
        Long departamentoId,
        String departamentoNombre,
        String codigoEmpleado,
        String documentoIdentidad,
        String nombres,
        String apellidos,
        String cargo,
        String telefono,
        LocalDate fechaIngreso,
        LocalDate fechaRetiro,
        EstadoEmpleado estado
) {
    public static EmpleadoResponse from(Empleado e) {
        return new EmpleadoResponse(
                e.getId(),
                e.getUsuario() != null ? e.getUsuario().getId() : null,
                e.getUsuario() != null ? e.getUsuario().getEmail() : null,
                e.getUsuario() != null ? e.getUsuario().getRol() : null,
                e.getDepartamento().getId(),
                e.getDepartamento().getNombre(),
                e.getCodigoEmpleado(),
                e.getDocumentoIdentidad(),
                e.getNombres(),
                e.getApellidos(),
                e.getCargo(),
                e.getTelefono(),
                e.getFechaIngreso(),
                e.getFechaRetiro(),
                e.getEstado()
        );
    }
}
