package com.asistencia.reporte;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReporteGeneradoRepository extends JpaRepository<ReporteGenerado, Long> {

    @EntityGraph(attributePaths = {"solicitadoPor", "departamento"})
    Page<ReporteGenerado> findAllByOrderByCreadoEnDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"solicitadoPor", "departamento"})
    Page<ReporteGenerado> findBySolicitadoPorIdOrderByCreadoEnDesc(Long usuarioId, Pageable pageable);
}
