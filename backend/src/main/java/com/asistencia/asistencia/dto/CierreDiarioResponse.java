package com.asistencia.asistencia.dto;

import java.time.LocalDate;

public record CierreDiarioResponse(
        LocalDate fecha,
        boolean esFestivo,
        String nombreFestivo,
        int empleadosEvaluados,
        int incompletosMarcados,
        int justificadosGenerados,
        int ausentesGenerados
) {}
