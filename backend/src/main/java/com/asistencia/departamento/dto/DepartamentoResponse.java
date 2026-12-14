package com.asistencia.departamento.dto;

import com.asistencia.departamento.Departamento;
import com.asistencia.empleado.Empleado;

import java.time.OffsetDateTime;

public record DepartamentoResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        Long supervisorId,
        String supervisorNombre,
        boolean activo,
        OffsetDateTime creadoEn
) {
    public static DepartamentoResponse from(Departamento d) {
        Empleado sup = d.getSupervisor();
        return new DepartamentoResponse(
                d.getId(),
                d.getCodigo(),
                d.getNombre(),
                d.getDescripcion(),
                sup != null ? sup.getId() : null,
                sup != null ? sup.getNombres() + " " + sup.getApellidos() : null,
                d.isActivo(),
                d.getCreadoEn()
        );
    }
}
