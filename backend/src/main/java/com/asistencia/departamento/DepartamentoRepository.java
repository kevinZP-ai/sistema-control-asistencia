package com.asistencia.departamento;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Override
    @EntityGraph(attributePaths = "supervisor")
    List<Departamento> findAll(Sort sort);

    @EntityGraph(attributePaths = "supervisor")
    List<Departamento> findBySupervisorUsuarioId(Long usuarioId);

    List<Departamento> findBySupervisorIdAndActivoTrue(Long supervisorId);
}
