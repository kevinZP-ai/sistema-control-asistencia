package com.asistencia.turno;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TurnoRepository extends JpaRepository<Turno, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    List<Turno> findByActivoTrueOrderByNombreAsc();
    List<Turno> findAllByOrderByNombreAsc();
}
