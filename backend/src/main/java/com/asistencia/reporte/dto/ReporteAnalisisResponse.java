package com.asistencia.reporte.dto;

import com.asistencia.common.enums.TipoReporte;

import java.time.LocalDate;
import java.util.List;

public record ReporteAnalisisResponse(
        LocalDate desde,
        LocalDate hasta,
        TipoReporte tipoReporte,
        int diasFestivosExcluidos,
        ReporteKpisResponse kpis,
        List<DepartamentoPuntualidadItem> porDepartamento,
        List<TendenciaSemanalItem> tendenciaSemanal,
        DetallePaginado detalle
) {
    public record DetallePaginado(
            List<ReporteDetalleItem> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}
