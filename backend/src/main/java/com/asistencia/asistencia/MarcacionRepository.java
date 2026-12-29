package com.asistencia.asistencia;

import com.asistencia.common.enums.TipoMarcacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface MarcacionRepository extends JpaRepository<Marcacion, Long> {

    @Query("""
            SELECT m FROM Marcacion m
            JOIN FETCH m.registradoPor u
            WHERE m.asistenciaDiaria.id = :asistenciaId
            ORDER BY m.id ASC
            """)
    List<Marcacion> findByAsistenciaDiariaIdOrderByIdAsc(@Param("asistenciaId") Long asistenciaId);

    Optional<Marcacion> findTopByAsistenciaDiariaIdAndTipoOrderByIdDesc(Long asistenciaDiariaId, TipoMarcacion tipo);

    @Query("""
            SELECT m FROM Marcacion m
            WHERE m.asistenciaDiaria.empleado.id = :empleadoId
              AND m.tipo = :tipo
              AND m.esAjuste = false
              AND m.fechaHoraRegistro >= :desde
            ORDER BY m.fechaHoraRegistro DESC
            """)
    List<Marcacion> findRecientesPorEmpleadoYTipo(
            @Param("empleadoId") Long empleadoId,
            @Param("tipo") TipoMarcacion tipo,
            @Param("desde") OffsetDateTime desde
    );
}
