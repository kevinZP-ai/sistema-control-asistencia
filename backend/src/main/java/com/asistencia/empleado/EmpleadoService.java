package com.asistencia.empleado;

import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.auth.Usuario;
import com.asistencia.auth.UsuarioRepository;
import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.departamento.Departamento;
import com.asistencia.departamento.DepartamentoRepository;
import com.asistencia.empleado.dto.EmpleadoCreateRequest;
import com.asistencia.empleado.dto.EmpleadoResponse;
import com.asistencia.empleado.dto.EmpleadoUpdateRequest;
import com.asistencia.empleado.dto.InactivarEmpleadoRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public EmpleadoService(
            EmpleadoRepository empleadoRepository,
            DepartamentoRepository departamentoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService
    ) {
        this.empleadoRepository = empleadoRepository;
        this.departamentoRepository = departamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public Page<EmpleadoResponse> buscar(String q, Long departamentoId, EstadoEmpleado estado,
                                         Pageable pageable, AuthenticatedUser currentUser) {
        List<Long> alcanceDepartamentos = null;
        if (currentUser.rol() == RolUsuario.SUPERVISOR) {
            alcanceDepartamentos = departamentoRepository.findBySupervisorUsuarioId(currentUser.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (alcanceDepartamentos.isEmpty()) {
                return Page.empty(pageable);
            }
        }
        String patron = (q != null && !q.isBlank()) ? "%" + q.trim().toLowerCase() + "%" : null;
        return empleadoRepository.buscar(alcanceDepartamentos, departamentoId, estado, patron, pageable)
                .map(EmpleadoResponse::from);
    }

    @Transactional(readOnly = true)
    public EmpleadoResponse obtenerPorId(Long id, AuthenticatedUser currentUser) {
        Empleado emp = buscarEntidad(id);
        if (currentUser.rol() == RolUsuario.SUPERVISOR) {
            List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(currentUser.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (!depIds.contains(emp.getDepartamento().getId())) {
                throw new AccessDeniedException("El empleado no pertenece a un departamento supervisado por ti.");
            }
        }
        return EmpleadoResponse.from(emp);
    }

    @Transactional
    public EmpleadoResponse crear(EmpleadoCreateRequest request, AuthenticatedUser actor) {
        if (request.rol() == RolUsuario.ADMIN_SISTEMA) {
            throw new AccessDeniedException("No tienes permisos para crear cuentas con rol ADMIN_SISTEMA.");
        }

        String codigo = request.codigoEmpleado().trim().toUpperCase();
        String documento = request.documentoIdentidad().trim();
        String email = request.email().trim().toLowerCase();

        if (empleadoRepository.existsByCodigoEmpleadoIgnoreCase(codigo)) {
            throw new BusinessConflictException("Ya existe un empleado con el código: " + codigo);
        }
        if (empleadoRepository.existsByDocumentoIdentidadIgnoreCase(documento)) {
            throw new BusinessConflictException("Ya existe un empleado con el documento de identidad: " + documento);
        }
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessConflictException("Ya existe una cuenta de usuario con el correo: " + email);
        }

        Departamento departamento = departamentoRepository.findById(request.departamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Departamento no encontrado con ID: " + request.departamentoId()));
        if (!departamento.isActivo()) {
            throw new BusinessConflictException("No se puede asignar un empleado a un departamento inactivo.");
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setRol(request.rol());
        usuario.setActivo(true);
        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        Empleado emp = new Empleado();
        emp.setUsuario(usuarioGuardado);
        emp.setDepartamento(departamento);
        emp.setCodigoEmpleado(codigo);
        emp.setDocumentoIdentidad(documento);
        emp.setNombres(request.nombres().trim());
        emp.setApellidos(request.apellidos().trim());
        emp.setCargo(request.cargo().trim());
        emp.setTelefono(request.telefono());
        emp.setFechaIngreso(request.fechaIngreso());
        emp.setEstado(EstadoEmpleado.ACTIVO);

        Empleado guardado = empleadoRepository.save(emp);
        auditoriaService.registrar(actor.usuarioId(), "EMPLEADOS", guardado.getId(), "CREAR",
                null, Map.of("codigoEmpleado", guardado.getCodigoEmpleado(), "departamentoId", departamento.getId()));
        return EmpleadoResponse.from(guardado);
    }

    @Transactional
    public EmpleadoResponse actualizar(Long id, EmpleadoUpdateRequest request, AuthenticatedUser actor) {
        Empleado emp = buscarEntidad(id);
        String codigo = request.codigoEmpleado().trim().toUpperCase();
        String documento = request.documentoIdentidad().trim();

        if (empleadoRepository.existsByCodigoEmpleadoIgnoreCaseAndIdNot(codigo, id)) {
            throw new BusinessConflictException("Ya existe otro empleado con el código: " + codigo);
        }
        if (empleadoRepository.existsByDocumentoIdentidadIgnoreCaseAndIdNot(documento, id)) {
            throw new BusinessConflictException("Ya existe otro empleado con el documento: " + documento);
        }

        Departamento departamento = departamentoRepository.findById(request.departamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Departamento no encontrado con ID: " + request.departamentoId()));
        if (!departamento.isActivo()) {
            throw new BusinessConflictException("El departamento destino se encuentra inactivo.");
        }
        if (emp.getFechaRetiro() != null && emp.getFechaRetiro().isBefore(request.fechaIngreso())) {
            throw new BadRequestException("La fecha de ingreso no puede ser posterior a la fecha de retiro.");
        }

        var anterior = Map.of("codigoEmpleado", emp.getCodigoEmpleado(), "departamentoId", emp.getDepartamento().getId());
        emp.setDepartamento(departamento);
        emp.setCodigoEmpleado(codigo);
        emp.setDocumentoIdentidad(documento);
        emp.setNombres(request.nombres().trim());
        emp.setApellidos(request.apellidos().trim());
        emp.setCargo(request.cargo().trim());
        emp.setTelefono(request.telefono());
        emp.setFechaIngreso(request.fechaIngreso());

        Empleado guardado = empleadoRepository.save(emp);
        auditoriaService.registrar(actor.usuarioId(), "EMPLEADOS", guardado.getId(), "ACTUALIZAR",
                anterior, Map.of("codigoEmpleado", guardado.getCodigoEmpleado(), "departamentoId", departamento.getId()));
        return EmpleadoResponse.from(guardado);
    }

    @Transactional
    public EmpleadoResponse inactivar(Long id, InactivarEmpleadoRequest request, AuthenticatedUser actor) {
        Empleado emp = buscarEntidad(id);
        if (request.fechaRetiro().isBefore(emp.getFechaIngreso())) {
            throw new BadRequestException("La fecha de retiro no puede ser anterior a la fecha de ingreso.");
        }
        List<Departamento> departamentosSupervisados = departamentoRepository.findBySupervisorIdAndActivoTrue(emp.getId());
        if (!departamentosSupervisados.isEmpty()) {
            throw new BusinessConflictException(
                    "No se puede inactivar al empleado porque es supervisor activo de " + departamentosSupervisados.size()
                            + " departamento(s). Reasigna el supervisor primero."
            );
        }

        EstadoEmpleado estadoAnterior = emp.getEstado();
        emp.setEstado(EstadoEmpleado.INACTIVO);
        emp.setFechaRetiro(request.fechaRetiro());
        if (emp.getUsuario() != null) {
            emp.getUsuario().setActivo(false);
            usuarioRepository.save(emp.getUsuario());
        }

        Empleado guardado = empleadoRepository.save(emp);
        auditoriaService.registrar(actor.usuarioId(), "EMPLEADOS", guardado.getId(), "INACTIVAR",
                Map.of("estado", estadoAnterior.name()),
                Map.of("estado", EstadoEmpleado.INACTIVO.name(), "fechaRetiro", request.fechaRetiro().toString()));
        return EmpleadoResponse.from(guardado);
    }

    private Empleado buscarEntidad(Long id) {
        return empleadoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado con ID: " + id));
    }
}
