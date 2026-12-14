package com.asistencia.empleado;

import com.asistencia.common.enums.EstadoEmpleado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {
    boolean existsByCodigoEmpleadoIgnoreCase(String codigoEmpleado);
    boolean existsByDocumentoIdentidadIgnoreCase(String documentoIdentidad);
    boolean existsByCodigoEmpleadoIgnoreCaseAndIdNot(String codigoEmpleado, Long id);
    boolean existsByDocumentoIdentidadIgnoreCaseAndIdNot(String documentoIdentidad, Long id);
    long countByDepartamentoIdAndEstado(Long departamentoId, EstadoEmpleado estado);

    @Query("""
            SELECT e FROM Empleado e
            JOIN FETCH e.departamento d
            LEFT JOIN FETCH e.usuario u
            WHERE (:departamentoIds IS NULL OR d.id IN :departamentoIds)
              AND (:departamentoId IS NULL OR d.id = :departamentoId)
              AND (:estado IS NULL OR e.estado = :estado)
              AND (:patron IS NULL OR
                   LOWER(e.nombres) LIKE :patron OR
                   LOWER(e.apellidos) LIKE :patron OR
                   LOWER(e.documentoIdentidad) LIKE :patron OR
                   LOWER(e.codigoEmpleado) LIKE :patron)
            """)
    Page<Empleado> buscar(
            @Param("departamentoIds") List<Long> departamentoIds,
            @Param("departamentoId") Long departamentoId,
            @Param("estado") EstadoEmpleado estado,
            @Param("patron") String patron,
            Pageable pageable
    );
}
