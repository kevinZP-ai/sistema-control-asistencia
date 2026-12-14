package com.asistencia.departamento;

import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.departamento.dto.DepartamentoRequest;
import com.asistencia.departamento.dto.DepartamentoResponse;
import com.asistencia.empleado.Empleado;
import com.asistencia.empleado.EmpleadoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DepartamentoService {

    private final DepartamentoRepository departamentoRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public DepartamentoService(
            DepartamentoRepository departamentoRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService
    ) {
        this.departamentoRepository = departamentoRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<DepartamentoResponse> listar(AuthenticatedUser currentUser) {
        List<Departamento> lista = (currentUser.rol() == RolUsuario.SUPERVISOR)
                ? departamentoRepository.findBySupervisorUsuarioId(currentUser.usuarioId())
                : departamentoRepository.findAll(Sort.by("nombre").ascending());
        return lista.stream().map(DepartamentoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DepartamentoResponse obtenerPorId(Long id, AuthenticatedUser currentUser) {
        Departamento dep = buscarEntidad(id);
        if (currentUser.rol() == RolUsuario.SUPERVISOR) {
            boolean esSupervisor = dep.getSupervisor() != null
                    && dep.getSupervisor().getUsuario() != null
                    && dep.getSupervisor().getUsuario().getId().equals(currentUser.usuarioId());
            if (!esSupervisor) {
                throw new AccessDeniedException("No supervisas este departamento.");
            }
        }
        return DepartamentoResponse.from(dep);
    }

    @Transactional
    public DepartamentoResponse crear(DepartamentoRequest request, AuthenticatedUser actor) {
        String codigo = request.codigo().trim().toUpperCase();
        String nombre = request.nombre().trim();
        if (departamentoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new BusinessConflictException("Ya existe un departamento con el código: " + codigo);
        }
        if (departamentoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessConflictException("Ya existe un departamento con el nombre: " + nombre);
        }

        Departamento dep = new Departamento();
        dep.setCodigo(codigo);
        dep.setNombre(nombre);
        dep.setDescripcion(request.descripcion());
        if (request.supervisorId() != null) {
            dep.setSupervisor(validarSupervisorActivo(request.supervisorId()));
        }

        Departamento guardado = departamentoRepository.save(dep);
        auditoriaService.registrar(actor.usuarioId(), "DEPARTAMENTOS", guardado.getId(), "CREAR",
                null, Map.of("codigo", guardado.getCodigo(), "nombre", guardado.getNombre()));
        return DepartamentoResponse.from(guardado);
    }

    @Transactional
    public DepartamentoResponse actualizar(Long id, DepartamentoRequest request, AuthenticatedUser actor) {
        Departamento dep = buscarEntidad(id);
        String codigo = request.codigo().trim().toUpperCase();
        String nombre = request.nombre().trim();

        if (departamentoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new BusinessConflictException("Ya existe otro departamento con el código: " + codigo);
        }
        if (departamentoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new BusinessConflictException("Ya existe otro departamento con el nombre: " + nombre);
        }

        var anterior = Map.of("codigo", dep.getCodigo(), "nombre", dep.getNombre());
        dep.setCodigo(codigo);
        dep.setNombre(nombre);
        dep.setDescripcion(request.descripcion());
        if (request.supervisorId() != null) {
            dep.setSupervisor(validarSupervisorActivo(request.supervisorId()));
        }

        Departamento guardado = departamentoRepository.save(dep);
        auditoriaService.registrar(actor.usuarioId(), "DEPARTAMENTOS", guardado.getId(), "ACTUALIZAR",
                anterior, Map.of("codigo", guardado.getCodigo(), "nombre", guardado.getNombre()));
        return DepartamentoResponse.from(guardado);
    }

    @Transactional
    public DepartamentoResponse asignarSupervisor(Long id, Long supervisorId, AuthenticatedUser actor) {
        Departamento dep = buscarEntidad(id);
        Long anteriorSupId = dep.getSupervisor() != null ? dep.getSupervisor().getId() : null;
        Empleado supervisor = (supervisorId != null) ? validarSupervisorActivo(supervisorId) : null;
        dep.setSupervisor(supervisor);
        Departamento guardado = departamentoRepository.save(dep);

        auditoriaService.registrar(actor.usuarioId(), "DEPARTAMENTOS", guardado.getId(), "ASIGNAR_SUPERVISOR",
                anteriorSupId != null ? Map.of("supervisorId", anteriorSupId) : null,
                supervisor != null ? Map.of("supervisorId", supervisor.getId()) : Map.of("supervisorId", "NONE"));
        return DepartamentoResponse.from(guardado);
    }

    @Transactional
    public DepartamentoResponse inactivar(Long id, AuthenticatedUser actor) {
        Departamento dep = buscarEntidad(id);
        long activos = empleadoRepository.countByDepartamentoIdAndEstado(id, EstadoEmpleado.ACTIVO);
        if (activos > 0) {
            throw new BusinessConflictException(
                    "No se puede inactivar el departamento porque tiene " + activos + " empleado(s) activo(s) vinculados."
            );
        }
        boolean activoAnterior = dep.isActivo();
        dep.setActivo(false);
        Departamento guardado = departamentoRepository.save(dep);
        auditoriaService.registrar(actor.usuarioId(), "DEPARTAMENTOS", guardado.getId(), "INACTIVAR",
                Map.of("activo", activoAnterior), Map.of("activo", false));
        return DepartamentoResponse.from(guardado);
    }

    private Departamento buscarEntidad(Long id) {
        return departamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Departamento no encontrado con ID: " + id));
    }

    private Empleado validarSupervisorActivo(Long supervisorId) {
        Empleado emp = empleadoRepository.findById(supervisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado supervisor no encontrado con ID: " + supervisorId));
        if (emp.getEstado() != EstadoEmpleado.ACTIVO) {
            throw new BusinessConflictException("El supervisor designado debe ser un empleado en estado ACTIVO.");
        }
        return emp;
    }
}
