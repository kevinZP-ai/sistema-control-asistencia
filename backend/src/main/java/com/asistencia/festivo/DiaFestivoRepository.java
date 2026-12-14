package com.asistencia.festivo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DiaFestivoRepository extends JpaRepository<DiaFestivo, Long> {
    boolean existsByFecha(LocalDate fecha);
    boolean existsByFechaAndIdNot(LocalDate fecha, Long id);
    List<DiaFestivo> findAllByOrderByFechaAsc();
    List<DiaFestivo> findByActivoTrueOrderByFechaAsc();
    List<DiaFestivo> findByFechaBetweenOrderByFechaAsc(LocalDate inicio, LocalDate fin);
    List<DiaFestivo> findByActivoTrueAndFechaBetweenOrderByFechaAsc(LocalDate inicio, LocalDate fin);
}
