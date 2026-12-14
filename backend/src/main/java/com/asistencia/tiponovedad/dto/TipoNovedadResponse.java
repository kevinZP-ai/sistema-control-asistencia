package com.asistencia.tiponovedad.dto;

import com.asistencia.tiponovedad.TipoNovedad;

public record TipoNovedadResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        boolean justificaAusencia,
        boolean esRemunerada,
        boolean requiereSoporte,
        boolean requiereAprobacion,
        boolean activo
) {
    public static TipoNovedadResponse from(TipoNovedad tn) {
        return new TipoNovedadResponse(
                tn.getId(),
                tn.getCodigo(),
                tn.getNombre(),
                tn.getDescripcion(),
                tn.isJustificaAusencia(),
                tn.isEsRemunerada(),
                tn.isRequiereSoporte(),
                tn.isRequiereAprobacion(),
                tn.isActivo()
        );
    }
}
