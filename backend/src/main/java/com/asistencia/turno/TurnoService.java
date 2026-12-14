package com.asistencia.turno;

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
import com.asistencia.empleado.Empleado;
import com.asistencia.empleado.EmpleadoRepository;
import com.asistencia.turno.dto.AsignarTurnoRequest;
import com.asistencia.turno.dto.EmpleadoTurnoResponse;
import com.asistencia.turno.dto.TurnoRequest;
import com.asistencia.turno.dto.TurnoResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TurnoService {

    private final TurnoRepository turnoRepository;
    private final EmpleadoTurnoRepository empleadoTurnoRepository;
    private final EmpleadoRepository empleadoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public TurnoService(
            TurnoRepository turnoRepository,
            EmpleadoTurnoRepository empleadoTurnoRepository,
            EmpleadoRepository empleadoRepository,
            DepartamentoRepository departamentoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.turnoRepository = turnoRepository;
        this.empleadoTurnoRepository = empleadoTurnoRepository;
        this.empleadoRepository = empleadoRepository;
        this.departamentoRepository = departamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<TurnoResponse> listar(boolean soloActivos) {
        List<Turno> turnos = soloActivos
                ? turnoRepository.findByActivoTrueOrderByNombreAsc()
                : turnoRepository.findAllByOrderByNombreAsc();
        return turnos.stream().map(TurnoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TurnoResponse obtenerPorId(Long id) {
        return TurnoResponse.from(buscarTurno(id));
    }

    @Transactional
    public TurnoResponse crear(TurnoRequest request, AuthenticatedUser actor) {
        String nombre = request.nombre().trim();
        validarHorarioYDias(request);
        if (turnoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessConflictException("Ya existe un turno con el nombre: " + nombre);
        }

        Turno turno = new Turno();
        turno.setNombre(nombre);
        turno.setHoraEntrada(request.horaEntrada());
        turno.setHoraSalida(request.horaSalida());
        turno.setDiasLaborables(convertirDias(request.diasLaborables()));

        Turno guardado = turnoRepository.save(turno);
        auditoriaService.registrar(actor.usuarioId(), "TURNOS", guardado.getId(), "CREAR",
                null, Map.of(
                        "nombre", guardado.getNombre(),
                        "horaEntrada", guardado.getHoraEntrada().toString(),
                        "horaSalida", guardado.getHoraSalida().toString()
                ));
        return TurnoResponse.from(guardado);
    }

    @Transactional
    public TurnoResponse actualizar(Long id, TurnoRequest request, AuthenticatedUser actor) {
        Turno turno = buscarTurno(id);
        String nombre = request.nombre().trim();
        validarHorarioYDias(request);
        if (turnoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new BusinessConflictException("Ya existe otro turno con el nombre: " + nombre);
        }

        var anterior = Map.of(
                "nombre", turno.getNombre(),
                "horaEntrada", turno.getHoraEntrada().toString(),
                "horaSalida", turno.getHoraSalida().toString()
        );

        turno.setNombre(nombre);
        turno.setHoraEntrada(request.horaEntrada());
        turno.setHoraSalida(request.horaSalida());

        Set<Short> nuevosDias = convertirDias(request.diasLaborables());
        turno.getDiasLaborables().removeIf(d -> !nuevosDias.contains(d));
        turno.getDiasLaborables().addAll(nuevosDias);

        Turno guardado = turnoRepository.save(turno);
        auditoriaService.registrar(actor.usuarioId(), "TURNOS", guardado.getId(), "ACTUALIZAR",
                anterior, Map.of(
                        "nombre", guardado.getNombre(),
                        "horaEntrada", guardado.getHoraEntrada().toString(),
                        "horaSalida", guardado.getHoraSalida().toString()
                ));
        return TurnoResponse.from(guardado);
    }

    @Transactional
    public TurnoResponse inactivar(Long id, AuthenticatedUser actor) {
        Turno turno = buscarTurno(id);
        boolean activoAnterior = turno.isActivo();
        turno.setActivo(false);
        Turno guardado = turnoRepository.save(turno);
        auditoriaService.registrar(actor.usuarioId(), "TURNOS", guardado.getId(), "INACTIVAR",
                Map.of("activo", activoAnterior), Map.of("activo", false));
        return TurnoResponse.from(guardado);
    }

    @Transactional(readOnly = true)
    public List<EmpleadoTurnoResponse> historialPorEmpleado(Long empleadoId, AuthenticatedUser currentUser) {
        Empleado empleado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado con ID: " + empleadoId));

        boolean esPropio = empleado.getUsuario() != null
                && empleado.getUsuario().getId().equals(currentUser.usuarioId());

        if (currentUser.rol() == RolUsuario.EMPLEADO) {
            if (!esPropio) {
                throw new AccessDeniedException("Solo puedes consultar tu propio historial de turnos.");
            }
        } else if (currentUser.rol() == RolUsuario.SUPERVISOR && !esPropio) {
            List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(currentUser.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (!depIds.contains(empleado.getDepartamento().getId())) {
                throw new AccessDeniedException("El empleado no pertenece a un departamento supervisado por ti.");
            }
        }

        return empleadoTurnoRepository.findByEmpleadoIdOrderByFechaInicioDesc(empleadoId)
                .stream()
                .map(EmpleadoTurnoResponse::from)
                .toList();
    }

    @Transactional
    public EmpleadoTurnoResponse asignarTurno(Long empleadoId, AsignarTurnoRequest request, AuthenticatedUser actor) {
        Empleado empleado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado con ID: " + empleadoId));
        if (empleado.getEstado() != EstadoEmpleado.ACTIVO) {
            throw new BusinessConflictException("No se puede asignar turno a un empleado que no está ACTIVO.");
        }

        Turno turno = buscarTurno(request.turnoId());
        if (!turno.isActivo()) {
            throw new BusinessConflictException("No se puede asignar un turno inactivo.");
        }

        LocalDate inicio = request.fechaInicio();
        LocalDate fin = request.fechaFin();
        if (fin != null && fin.isBefore(inicio)) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }

        Long asignacionCerradaId = null;
        Optional<EmpleadoTurno> abiertaOpt = empleadoTurnoRepository.findByEmpleadoIdAndFechaFinIsNull(empleadoId);
        if (abiertaOpt.isPresent()) {
            EmpleadoTurno abierta = abiertaOpt.get();
            if (!inicio.isAfter(abierta.getFechaInicio())) {
                throw new BusinessConflictException(
                        "La fecha de inicio (" + inicio + ") se solapa con la asignación vigente iniciada el "
                                + abierta.getFechaInicio() + "."
                );
            }
            abierta.setFechaFin(inicio.minusDays(1));
            empleadoTurnoRepository.saveAndFlush(abierta);
            asignacionCerradaId = abierta.getId();
        }

        boolean haySolapamiento = (fin == null)
                ? empleadoTurnoRepository.existsSolapamientoSinFin(empleadoId, inicio)
                : empleadoTurnoRepository.existsSolapamientoConFin(empleadoId, inicio, fin);
        if (haySolapamiento) {
            throw new BusinessConflictException(
                    "El rango de vigencia solicitado se solapa con una asignación de turno existente."
            );
        }

        Usuario asignador = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));

        EmpleadoTurno nueva = new EmpleadoTurno();
        nueva.setEmpleado(empleado);
        nueva.setTurno(turno);
        nueva.setFechaInicio(inicio);
        nueva.setFechaFin(fin);
        nueva.setAsignadoPor(asignador);

        EmpleadoTurno guardada = empleadoTurnoRepository.saveAndFlush(nueva);

        Map<String, Object> detalleNuevo = new LinkedHashMap<>();
        detalleNuevo.put("empleadoId", empleadoId);
        detalleNuevo.put("turnoId", turno.getId());
        detalleNuevo.put("fechaInicio", inicio.toString());
        if (fin != null) {
            detalleNuevo.put("fechaFin", fin.toString());
        }
        if (asignacionCerradaId != null) {
            detalleNuevo.put("asignacionAnteriorCerradaId", asignacionCerradaId);
        }

        auditoriaService.registrar(actor.usuarioId(), "EMPLEADO_TURNOS", guardada.getId(), "CAMBIAR_TURNO",
                null, detalleNuevo);
        return EmpleadoTurnoResponse.from(guardada);
    }

    private Turno buscarTurno(Long id) {
        return turnoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Turno no encontrado con ID: " + id));
    }

    private void validarHorarioYDias(TurnoRequest request) {
        if (!request.horaSalida().isAfter(request.horaEntrada())) {
            throw new BadRequestException("La hora de salida debe ser estrictamente posterior a la hora de entrada (turnos diurnos).");
        }
        if (request.diasLaborables() == null || request.diasLaborables().isEmpty()) {
            throw new BadRequestException("Debe especificar al menos un día laborable entre 1 (Lunes) y 7 (Domingo).");
        }
        boolean diaInvalido = request.diasLaborables().stream().anyMatch(d -> d == null || d < 1 || d > 7);
        if (diaInvalido) {
            throw new BadRequestException("Cada día laborable debe estar entre 1 (Lunes) y 7 (Domingo).");
        }
    }

    private Set<Short> convertirDias(List<Integer> dias) {
        return dias.stream()
                .map(Integer::shortValue)
                .collect(Collectors.toCollection(HashSet::new));
    }
}
