package com.asistencia.auditoria;

import java.time.OffsetDateTime;

public record AuditoriaResponse(
        Long id,
        Long usuarioId,
        String entidad,
        Long entidadId,
        String accion,
        String datosAnteriores,
        String datosNuevos,
        String ipOrigen,
        OffsetDateTime creadoEn
) {
    public static AuditoriaResponse from(AuditoriaEvento e) {
        return new AuditoriaResponse(
                e.getId(),
                e.getUsuarioId(),
                e.getEntidad(),
                e.getEntidadId(),
                e.getAccion(),
                e.getDatosAnteriores(),
                e.getDatosNuevos(),
                e.getIpOrigen(),
                e.getCreadoEn()
        );
    }
}
