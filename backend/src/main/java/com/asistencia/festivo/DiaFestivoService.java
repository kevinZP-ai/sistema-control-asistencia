package com.asistencia.festivo;

import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.festivo.dto.DiaFestivoRequest;
import com.asistencia.festivo.dto.DiaFestivoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class DiaFestivoService {

    private final DiaFestivoRepository repository;
    private final AuditoriaService auditoriaService;

    public DiaFestivoService(DiaFestivoRepository repository, AuditoriaService auditoriaService) {
        this.repository = repository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<DiaFestivoResponse> listar(Integer anio, boolean soloActivos) {
        List<DiaFestivo> lista;
        if (anio != null) {
            if (anio < 1900 || anio > 2200) {
                throw new BadRequestException("El parámetro 'anio' debe estar comprendido entre 1900 y 2200.");
            }
            LocalDate inicio = LocalDate.of(anio, 1, 1);
            LocalDate fin = LocalDate.of(anio, 12, 31);
            lista = soloActivos
                    ? repository.findByActivoTrueAndFechaBetweenOrderByFechaAsc(inicio, fin)
                    : repository.findByFechaBetweenOrderByFechaAsc(inicio, fin);
        } else {
            lista = soloActivos
                    ? repository.findByActivoTrueOrderByFechaAsc()
                    : repository.findAllByOrderByFechaAsc();
        }
        return lista.stream().map(DiaFestivoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DiaFestivoResponse obtenerPorId(Long id) {
        return DiaFestivoResponse.from(buscar(id));
    }

    @Transactional
    public DiaFestivoResponse crear(DiaFestivoRequest request, AuthenticatedUser actor) {
        if (repository.existsByFecha(request.fecha())) {
            throw new BusinessConflictException("Ya existe un día festivo registrado para la fecha: " + request.fecha());
        }
        DiaFestivo df = new DiaFestivo();
        df.setFecha(request.fecha());
        df.setNombre(request.nombre().trim());
        df.setDescripcion(request.descripcion());

        DiaFestivo guardado = repository.save(df);
        auditoriaService.registrar(actor.usuarioId(), "DIAS_FESTIVOS", guardado.getId(), "CREAR",
                null, Map.of("fecha", guardado.getFecha().toString(), "nombre", guardado.getNombre()));
        return DiaFestivoResponse.from(guardado);
    }

    @Transactional
    public DiaFestivoResponse actualizar(Long id, DiaFestivoRequest request, AuthenticatedUser actor) {
        DiaFestivo df = buscar(id);
        if (repository.existsByFechaAndIdNot(request.fecha(), id)) {
            throw new BusinessConflictException("Ya existe otro día festivo para la fecha: " + request.fecha());
        }
        var anterior = Map.of("fecha", df.getFecha().toString(), "nombre", df.getNombre());
        df.setFecha(request.fecha());
        df.setNombre(request.nombre().trim());
        df.setDescripcion(request.descripcion());

        DiaFestivo guardado = repository.save(df);
        auditoriaService.registrar(actor.usuarioId(), "DIAS_FESTIVOS", guardado.getId(), "ACTUALIZAR",
                anterior, Map.of("fecha", guardado.getFecha().toString(), "nombre", guardado.getNombre()));
        return DiaFestivoResponse.from(guardado);
    }

    @Transactional
    public DiaFestivoResponse inactivar(Long id, AuthenticatedUser actor) {
        DiaFestivo df = buscar(id);
        boolean activoAnterior = df.isActivo();
        df.setActivo(false);
        DiaFestivo guardado = repository.save(df);
        auditoriaService.registrar(actor.usuarioId(), "DIAS_FESTIVOS", guardado.getId(), "INACTIVAR",
                Map.of("activo", activoAnterior), Map.of("activo", false));
        return DiaFestivoResponse.from(guardado);
    }

    private DiaFestivo buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Día festivo no encontrado con ID: " + id));
    }
}
