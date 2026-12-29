package com.asistencia.sistema.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

public record HoraOficialResponse(
        OffsetDateTime fechaHoraServidor,
        LocalDate fecha,
        LocalTime hora,
        String zonaHoraria,
        boolean esFestivoHoy,
        String nombreFestivoHoy
) {}
