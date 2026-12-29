package com.asistencia.novedad;

import com.asistencia.common.enums.EstadoNovedad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface NovedadRepository extends JpaRepository<Novedad, Long> {

    @Query("""
            SELECT COUNT(n) > 0
            FROM Novedad n
            WHERE n.empleado.id = :empleadoId
              AND n.estado IN (com.asistencia.common.enums.EstadoNovedad.PENDIENTE,
                               com.asistencia.common.enums.EstadoNovedad.APROBADA)
              AND n.fechaInicio <= :fechaFin
              AND n.fechaFin >= :fechaInicio
            """)
    boolean existsSolapamientoActivo(
            @Param("empleadoId") Long empleadoId,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin
    );

    @EntityGraph(attributePaths = {"empleado", "empleado.usuario", "empleado.departamento", "tipoNovedad", "aprobador"})
    @Query("""
            SELECT n FROM Novedad n
            JOIN n.empleado e
            JOIN e.departamento d
            WHERE (:soloEmpleadoId IS NULL OR e.id = :soloEmpleadoId)
              AND (:alcanceDepartamentoIds IS NULL OR d.id IN :alcanceDepartamentoIds OR e.id = :propioEmpleadoId)
              AND (:estado IS NULL OR n.estado = :estado)
              AND (:tipoNovedadId IS NULL OR n.tipoNovedad.id = :tipoNovedadId)
              AND (:departamentoId IS NULL OR d.id = :departamentoId)
              AND (:patron IS NULL OR
                   LOWER(e.nombres) LIKE :patron OR
                   LOWER(e.apellidos) LIKE :patron OR
                   LOWER(e.codigoEmpleado) LIKE :patron OR
                   LOWER(n.motivo) LIKE :patron)
            ORDER BY n.id DESC
            """)
    Page<Novedad> buscar(
            @Param("soloEmpleadoId") Long soloEmpleadoId,
            @Param("alcanceDepartamentoIds") List<Long> alcanceDepartamentoIds,
            @Param("propioEmpleadoId") Long propioEmpleadoId,
            @Param("estado") EstadoNovedad estado,
            @Param("tipoNovedadId") Long tipoNovedadId,
            @Param("departamentoId") Long departamentoId,
            @Param("patron") String patron,
            Pageable pageable
    );

    @Query("""
            SELECT n.estado, COUNT(n)
            FROM Novedad n
            JOIN n.empleado e
            JOIN e.departamento d
            WHERE (:soloEmpleadoId IS NULL OR e.id = :soloEmpleadoId)
              AND (:alcanceDepartamentoIds IS NULL OR d.id IN :alcanceDepartamentoIds OR e.id = :propioEmpleadoId)
            GROUP BY n.estado
            """)
    List<Object[]> contarPorEstado(
            @Param("soloEmpleadoId") Long soloEmpleadoId,
            @Param("alcanceDepartamentoIds") List<Long> alcanceDepartamentoIds,
            @Param("propioEmpleadoId") Long propioEmpleadoId
    );

    @Query("""
            SELECT n.tipoNovedad.nombre, COUNT(n)
            FROM Novedad n
            JOIN n.empleado e
            JOIN e.departamento d
            WHERE n.estado = com.asistencia.common.enums.EstadoNovedad.APROBADA
              AND n.fechaFin >= :desde
              AND n.fechaInicio <= :hasta
              AND (:departamentoIds IS NULL OR d.id IN :departamentoIds)
              AND (:departamentoId IS NULL OR d.id = :departamentoId)
              AND (:empleadoId IS NULL OR e.id = :empleadoId)
            GROUP BY n.tipoNovedad.nombre
            """)
    List<Object[]> contarAprobadasPorTipoEnRango(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("departamentoIds") List<Long> departamentoIds,
            @Param("departamentoId") Long departamentoId,
            @Param("empleadoId") Long empleadoId
    );
}
