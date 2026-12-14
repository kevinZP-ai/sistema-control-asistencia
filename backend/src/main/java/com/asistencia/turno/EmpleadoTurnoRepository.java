package com.asistencia.turno;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmpleadoTurnoRepository extends JpaRepository<EmpleadoTurno, Long> {

    List<EmpleadoTurno> findByEmpleadoIdOrderByFechaInicioDesc(Long empleadoId);

    Optional<EmpleadoTurno> findByEmpleadoIdAndFechaFinIsNull(Long empleadoId);

    @Query("""
            SELECT COUNT(et) > 0
            FROM EmpleadoTurno et
            WHERE et.empleado.id = :empleadoId
              AND (et.fechaFin IS NULL OR et.fechaFin >= :fechaInicio)
            """)
    boolean existsSolapamientoSinFin(
            @Param("empleadoId") Long empleadoId,
            @Param("fechaInicio") LocalDate fechaInicio
    );

    @Query("""
            SELECT COUNT(et) > 0
            FROM EmpleadoTurno et
            WHERE et.empleado.id = :empleadoId
              AND (et.fechaFin IS NULL OR et.fechaFin >= :fechaInicio)
              AND et.fechaInicio <= :fechaFin
            """)
    boolean existsSolapamientoConFin(
            @Param("empleadoId") Long empleadoId,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin
    );
}
