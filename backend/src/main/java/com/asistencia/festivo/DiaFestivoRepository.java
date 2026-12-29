package com.asistencia.festivo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiaFestivoRepository extends JpaRepository<DiaFestivo, Long> {
    boolean existsByFecha(LocalDate fecha);
    boolean existsByFechaAndIdNot(LocalDate fecha, Long id);
    Optional<DiaFestivo> findByFechaAndActivoTrue(LocalDate fecha);
    List<DiaFestivo> findAllByOrderByFechaAsc();
    List<DiaFestivo> findByActivoTrueOrderByFechaAsc();
    List<DiaFestivo> findByFechaBetweenOrderByFechaAsc(LocalDate inicio, LocalDate fin);
    List<DiaFestivo> findByActivoTrueAndFechaBetweenOrderByFechaAsc(LocalDate inicio, LocalDate fin);
}
