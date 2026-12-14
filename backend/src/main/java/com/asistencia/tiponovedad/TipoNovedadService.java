package com.asistencia.tiponovedad;

import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.tiponovedad.dto.TipoNovedadRequest;
import com.asistencia.tiponovedad.dto.TipoNovedadResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class TipoNovedadService {

    private final TipoNovedadRepository repository;
    private final AuditoriaService auditoriaService;

    public TipoNovedadService(TipoNovedadRepository repository, AuditoriaService auditoriaService) {
        this.repository = repository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<TipoNovedadResponse> listar(boolean soloActivos) {
        List<TipoNovedad> lista = soloActivos
                ? repository.findByActivoTrueOrderByNombreAsc()
                : repository.findAllByOrderByNombreAsc();
        return lista.stream().map(TipoNovedadResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TipoNovedadResponse obtenerPorId(Long id) {
        return TipoNovedadResponse.from(buscar(id));
    }

    @Transactional
    public TipoNovedadResponse crear(TipoNovedadRequest request, AuthenticatedUser actor) {
        String codigo = request.codigo().trim().toUpperCase();
        String nombre = request.nombre().trim();

        if (repository.existsByCodigoIgnoreCase(codigo)) {
            throw new BusinessConflictException("Ya existe un tipo de novedad con el código: " + codigo);
        }
        if (repository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessConflictException("Ya existe un tipo de novedad con el nombre: " + nombre);
        }

        TipoNovedad tn = new TipoNovedad();
        tn.setCodigo(codigo);
        tn.setNombre(nombre);
        tn.setDescripcion(request.descripcion());
        tn.setJustificaAusencia(request.justificaAusencia() == null || request.justificaAusencia());
        tn.setEsRemunerada(request.esRemunerada() == null || request.esRemunerada());
        tn.setRequiereSoporte(Boolean.TRUE.equals(request.requiereSoporte()));
        tn.setRequiereAprobacion(request.requiereAprobacion() == null || request.requiereAprobacion());

        TipoNovedad guardado = repository.save(tn);
        auditoriaService.registrar(actor.usuarioId(), "TIPOS_NOVEDAD", guardado.getId(), "CREAR",
                null, Map.of("codigo", guardado.getCodigo(), "nombre", guardado.getNombre()));
        return TipoNovedadResponse.from(guardado);
    }

    @Transactional
    public TipoNovedadResponse actualizar(Long id, TipoNovedadRequest request, AuthenticatedUser actor) {
        TipoNovedad tn = buscar(id);
        String codigo = request.codigo().trim().toUpperCase();
        String nombre = request.nombre().trim();

        if (repository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new BusinessConflictException("Ya existe otro tipo de novedad con el código: " + codigo);
        }
        if (repository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new BusinessConflictException("Ya existe otro tipo de novedad con el nombre: " + nombre);
        }

        var anterior = Map.of("codigo", tn.getCodigo(), "nombre", tn.getNombre());
        tn.setCodigo(codigo);
        tn.setNombre(nombre);
        tn.setDescripcion(request.descripcion());
        if (request.justificaAusencia() != null) {
            tn.setJustificaAusencia(request.justificaAusencia());
        }
        if (request.esRemunerada() != null) {
            tn.setEsRemunerada(request.esRemunerada());
        }
        if (request.requiereSoporte() != null) {
            tn.setRequiereSoporte(request.requiereSoporte());
        }
        if (request.requiereAprobacion() != null) {
            tn.setRequiereAprobacion(request.requiereAprobacion());
        }

        TipoNovedad guardado = repository.save(tn);
        auditoriaService.registrar(actor.usuarioId(), "TIPOS_NOVEDAD", guardado.getId(), "ACTUALIZAR",
                anterior, Map.of("codigo", guardado.getCodigo(), "nombre", guardado.getNombre()));
        return TipoNovedadResponse.from(guardado);
    }

    @Transactional
    public TipoNovedadResponse inactivar(Long id, AuthenticatedUser actor) {
        TipoNovedad tn = buscar(id);
        boolean activoAnterior = tn.isActivo();
        tn.setActivo(false);
        TipoNovedad guardado = repository.save(tn);
        auditoriaService.registrar(actor.usuarioId(), "TIPOS_NOVEDAD", guardado.getId(), "INACTIVAR",
                Map.of("activo", activoAnterior), Map.of("activo", false));
        return TipoNovedadResponse.from(guardado);
    }

    private TipoNovedad buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de novedad no encontrado con ID: " + id));
    }
}
