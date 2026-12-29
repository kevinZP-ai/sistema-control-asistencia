package com.asistencia.asistencia;

import com.asistencia.common.enums.EstadoAsistencia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AsistenciaDiariaRepository extends JpaRepository<AsistenciaDiaria, Long> {

    @EntityGraph(attributePaths = {"empleado", "empleado.departamento", "turno"})
    Optional<AsistenciaDiaria> findByEmpleadoIdAndFecha(Long empleadoId, LocalDate fecha);

    @EntityGraph(attributePaths = {"empleado", "empleado.departamento", "turno"})
    List<AsistenciaDiaria> findTop5ByEmpleadoIdAndFechaLessThanOrderByFechaDesc(Long empleadoId, LocalDate fecha);

    @EntityGraph(attributePaths = {"empleado", "empleado.departamento", "turno"})
    List<AsistenciaDiaria> findByEmpleadoIdAndFechaBetweenOrderByFechaDesc(Long empleadoId, LocalDate desde, LocalDate hasta);

    @EntityGraph(attributePaths = {"empleado", "empleado.departamento", "turno"})
    Page<AsistenciaDiaria> findByEmpleadoIdAndFechaBetweenOrderByFechaDesc(
            Long empleadoId, LocalDate desde, LocalDate hasta, Pageable pageable);

    @Query("""
            SELECT a FROM AsistenciaDiaria a
            JOIN FETCH a.empleado e
            JOIN FETCH e.departamento d
            JOIN FETCH a.turno t
            WHERE a.fecha = :fecha
              AND (:departamentoIds IS NULL OR d.id IN :departamentoIds)
              AND (:departamentoId IS NULL OR d.id = :departamentoId)
            """)
    List<AsistenciaDiaria> findByFechaAndAlcance(
            @Param("fecha") LocalDate fecha,
            @Param("departamentoIds") List<Long> departamentoIds,
            @Param("departamentoId") Long departamentoId
    );

    @Query("""
            SELECT a FROM AsistenciaDiaria a
            JOIN FETCH a.empleado e
            JOIN FETCH e.departamento d
            JOIN FETCH a.turno t
            WHERE a.fecha >= :desde
              AND a.fecha <= :hasta
              AND (:departamentoIds IS NULL OR d.id IN :departamentoIds)
              AND (:departamentoId IS NULL OR d.id = :departamentoId)
              AND (:empleadoId IS NULL OR e.id = :empleadoId)
              AND (:estado IS NULL OR a.estado = :estado)
            ORDER BY a.fecha DESC, e.apellidos ASC, e.nombres ASC
            """)
    List<AsistenciaDiaria> findParaReporte(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("departamentoIds") List<Long> departamentoIds,
            @Param("departamentoId") Long departamentoId,
            @Param("empleadoId") Long empleadoId,
            @Param("estado") EstadoAsistencia estado
    );
}
