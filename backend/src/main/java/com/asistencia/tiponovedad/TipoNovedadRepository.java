package com.asistencia.tiponovedad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoNovedadRepository extends JpaRepository<TipoNovedad, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    List<TipoNovedad> findAllByOrderByNombreAsc();
    List<TipoNovedad> findByActivoTrueOrderByNombreAsc();
}
