package com.asistencia.festivo.dto;

import com.asistencia.festivo.DiaFestivo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record DiaFestivoResponse(
        Long id,
        LocalDate fecha,
        String nombre,
        String descripcion,
        boolean activo,
        OffsetDateTime creadoEn
) {
    public static DiaFestivoResponse from(DiaFestivo df) {
        return new DiaFestivoResponse(
                df.getId(),
                df.getFecha(),
                df.getNombre(),
                df.getDescripcion(),
                df.isActivo(),
                df.getCreadoEn()
        );
    }
}
