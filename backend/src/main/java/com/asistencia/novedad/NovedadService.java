package com.asistencia.novedad;

import com.asistencia.asistencia.AsistenciaDiaria;
import com.asistencia.asistencia.AsistenciaDiariaRepository;
import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.auth.Usuario;
import com.asistencia.auth.UsuarioRepository;
import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.common.enums.EstadoNovedad;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.departamento.Departamento;
import com.asistencia.departamento.DepartamentoRepository;
import com.asistencia.empleado.Empleado;
import com.asistencia.empleado.EmpleadoRepository;
import com.asistencia.festivo.DiaFestivo;
import com.asistencia.festivo.DiaFestivoRepository;
import com.asistencia.novedad.dto.ContadoresNovedadResponse;
import com.asistencia.novedad.dto.NovedadResponse;
import com.asistencia.tiponovedad.TipoNovedad;
import com.asistencia.tiponovedad.TipoNovedadRepository;
import com.asistencia.turno.EmpleadoTurno;
import com.asistencia.turno.EmpleadoTurnoRepository;
import com.asistencia.turno.Turno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class NovedadService {

    private final NovedadRepository novedadRepository;
    private final TipoNovedadRepository tipoNovedadRepository;
    private final EmpleadoRepository empleadoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpleadoTurnoRepository empleadoTurnoRepository;
    private final DiaFestivoRepository diaFestivoRepository;
    private final AsistenciaDiariaRepository asistenciaRepository;
    private final SoporteStorageService storageService;
    private final AuditoriaService auditoriaService;
    private final Clock clock;

    public NovedadService(
            NovedadRepository novedadRepository,
            TipoNovedadRepository tipoNovedadRepository,
            EmpleadoRepository empleadoRepository,
            DepartamentoRepository departamentoRepository,
            UsuarioRepository usuarioRepository,
            EmpleadoTurnoRepository empleadoTurnoRepository,
            DiaFestivoRepository diaFestivoRepository,
            AsistenciaDiariaRepository asistenciaRepository,
            SoporteStorageService storageService,
            AuditoriaService auditoriaService,
            Clock clock
    ) {
        this.novedadRepository = novedadRepository;
        this.tipoNovedadRepository = tipoNovedadRepository;
        this.empleadoRepository = empleadoRepository;
        this.departamentoRepository = departamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.empleadoTurnoRepository = empleadoTurnoRepository;
        this.diaFestivoRepository = diaFestivoRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.storageService = storageService;
        this.auditoriaService = auditoriaService;
        this.clock = clock;
    }

    @Transactional
    public NovedadResponse crear(
            Long tipoNovedadId,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            LocalTime horaInicio,
            LocalTime horaFin,
            String motivo,
            Long empleadoIdOpcional,
            MultipartFile soporte,
            AuthenticatedUser actor
    ) {
        if (tipoNovedadId == null || fechaInicio == null || fechaFin == null || motivo == null || motivo.isBlank()) {
            throw new BadRequestException("Tipo de novedad, fechas de inicio/fin y motivo son obligatorios.");
        }
        if (fechaFin.isBefore(fechaInicio)) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(fechaInicio, fechaFin) + 1 > 366) {
            throw new BadRequestException("El rango máximo permitido para una novedad es de 366 días.");
        }
        if ((horaInicio != null) != (horaFin != null)) {
            throw new BadRequestException("Para un permiso parcial por horas debe indicar tanto hora de inicio como hora de fin.");
        }
        if (horaInicio != null && horaFin != null && !horaFin.isAfter(horaInicio)) {
            throw new BadRequestException("La hora de fin debe ser posterior a la hora de inicio.");
        }

        Empleado empleado;
        if (empleadoIdOpcional != null && actor.rol() == RolUsuario.ADMIN_RRHH) {
            empleado = empleadoRepository.findById(empleadoIdOpcional)
                    .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado con ID: " + empleadoIdOpcional));
        } else {
            empleado = empleadoRepository.findByUsuarioId(actor.usuarioId())
                    .orElseThrow(() -> new BusinessConflictException("Tu cuenta no tiene un perfil de empleado asociado."));
        }
        if (empleado.getEstado() != EstadoEmpleado.ACTIVO) {
            throw new BusinessConflictException("Solo los empleados en estado ACTIVO pueden radicar novedades.");
        }

        TipoNovedad tipo = tipoNovedadRepository.findById(tipoNovedadId)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de novedad no encontrado con ID: " + tipoNovedadId));
        if (!tipo.isActivo()) {
            throw new BusinessConflictException("El tipo de novedad seleccionado se encuentra inactivo.");
        }

        boolean haySoporte = soporte != null && !soporte.isEmpty();
        if (tipo.isRequiereSoporte() && !haySoporte) {
            throw new BadRequestException("El tipo de novedad '" + tipo.getNombre() + "' exige adjuntar un soporte documental (PDF, JPG o PNG ≤ 5 MB).");
        }

        if (novedadRepository.existsSolapamientoActivo(empleado.getId(), fechaInicio, fechaFin)) {
            throw new BusinessConflictException("Ya existe una novedad PENDIENTE o APROBADA que se solapa con el rango de fechas solicitado.");
        }

        String claveSoporte = haySoporte ? storageService.guardar(soporte) : null;

        Novedad novedad = new Novedad();
        novedad.setEmpleado(empleado);
        novedad.setTipoNovedad(tipo);
        novedad.setFechaInicio(fechaInicio);
        novedad.setFechaFin(fechaFin);
        novedad.setHoraInicio(horaInicio);
        novedad.setHoraFin(horaFin);
        novedad.setMotivo(motivo.trim());
        novedad.setUrlSoporte(claveSoporte);

        if (!tipo.isRequiereAprobacion()) {
            Usuario usuario = usuarioRepository.findById(actor.usuarioId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));
            novedad.setEstado(EstadoNovedad.APROBADA);
            novedad.setAprobador(usuario);
            novedad.setFechaResolucion(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
            novedad.setComentarioResolucion("Aprobación automática según configuración del tipo de novedad.");
        } else {
            novedad.setEstado(EstadoNovedad.PENDIENTE);
        }

        Novedad guardada = novedadRepository.saveAndFlush(novedad);
        if (guardada.getEstado() == EstadoNovedad.APROBADA) {
            sincronizarAsistenciaJustificada(guardada);
        }

        auditoriaService.registrar(actor.usuarioId(), "NOVEDADES", guardada.getId(), "CREAR",
                null, Map.of(
                        "empleadoId", empleado.getId(),
                        "tipoNovedad", tipo.getCodigo(),
                        "fechaInicio", fechaInicio.toString(),
                        "fechaFin", fechaFin.toString(),
                        "estado", guardada.getEstado().name()
                ));
        return NovedadResponse.from(guardada);
    }

    @Transactional(readOnly = true)
    public Page<NovedadResponse> listar(
            EstadoNovedad estado, Long tipoNovedadId, Long departamentoId, String q, Pageable pageable, AuthenticatedUser actor
    ) {
        AlcanceNovedad alcance = resolverAlcance(actor);
        if (alcance.sinResultados) {
            return Page.empty(pageable);
        }
        String patron = (q != null && !q.isBlank()) ? "%" + q.trim().toLowerCase() + "%" : null;
        return novedadRepository.buscar(
                alcance.soloEmpleadoId,
                alcance.alcanceDepartamentoIds,
                alcance.propioEmpleadoId,
                estado,
                tipoNovedadId,
                departamentoId,
                patron,
                pageable
        ).map(NovedadResponse::from);
    }

    @Transactional(readOnly = true)
    public ContadoresNovedadResponse contadores(AuthenticatedUser actor) {
        AlcanceNovedad alcance = resolverAlcance(actor);
        if (alcance.sinResultados) {
            return new ContadoresNovedadResponse(0, 0, 0, 0);
        }
        Map<EstadoNovedad, Long> mapa = new EnumMap<>(EstadoNovedad.class);
        for (Object[] row : novedadRepository.contarPorEstado(
                alcance.soloEmpleadoId, alcance.alcanceDepartamentoIds, alcance.propioEmpleadoId)) {
            mapa.put((EstadoNovedad) row[0], (Long) row[1]);
        }
        return new ContadoresNovedadResponse(
                mapa.getOrDefault(EstadoNovedad.PENDIENTE, 0L),
                mapa.getOrDefault(EstadoNovedad.APROBADA, 0L),
                mapa.getOrDefault(EstadoNovedad.RECHAZADA, 0L),
                mapa.getOrDefault(EstadoNovedad.CANCELADA, 0L)
        );
    }

    @Transactional(readOnly = true)
    public NovedadResponse obtenerPorId(Long id, AuthenticatedUser actor) {
        Novedad novedad = buscarConPermisoLectura(id, actor);
        return NovedadResponse.from(novedad);
    }

    @Transactional(readOnly = true)
    public SoporteStorageService.SoporteCargado descargarSoporte(Long id, AuthenticatedUser actor) {
        Novedad novedad = buscarConPermisoLectura(id, actor);
        if (novedad.getUrlSoporte() == null || novedad.getUrlSoporte().isBlank()) {
            throw new ResourceNotFoundException("Esta novedad no tiene soporte documental adjunto.");
        }
        return storageService.cargar(novedad.getUrlSoporte());
    }

    @Transactional
    public NovedadResponse aprobar(Long id, String comentario, AuthenticatedUser actor) {
        Novedad novedad = buscarConPermisoResolucion(id, actor);
        if (novedad.getEstado() != EstadoNovedad.PENDIENTE) {
            throw new BusinessConflictException("Solo se pueden aprobar novedades en estado PENDIENTE.");
        }
        Usuario aprobador = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));

        novedad.setEstado(EstadoNovedad.APROBADA);
        novedad.setAprobador(aprobador);
        novedad.setFechaResolucion(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        novedad.setComentarioResolucion(comentario != null && !comentario.isBlank() ? comentario.trim() : null);

        Novedad guardada = novedadRepository.saveAndFlush(novedad);
        int diasSincronizados = sincronizarAsistenciaJustificada(guardada);

        auditoriaService.registrar(actor.usuarioId(), "NOVEDADES", guardada.getId(), "APROBAR",
                Map.of("estado", EstadoNovedad.PENDIENTE.name()),
                Map.of("estado", EstadoNovedad.APROBADA.name(), "diasJustificados", diasSincronizados));
        return NovedadResponse.from(guardada);
    }

    @Transactional
    public NovedadResponse rechazar(Long id, String comentario, AuthenticatedUser actor) {
        if (comentario == null || comentario.isBlank()) {
            throw new BadRequestException("El comentario de resolución es obligatorio al rechazar una novedad.");
        }
        Novedad novedad = buscarConPermisoResolucion(id, actor);
        if (novedad.getEstado() != EstadoNovedad.PENDIENTE) {
            throw new BusinessConflictException("Solo se pueden rechazar novedades en estado PENDIENTE.");
        }
        Usuario aprobador = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));

        novedad.setEstado(EstadoNovedad.RECHAZADA);
        novedad.setAprobador(aprobador);
        novedad.setFechaResolucion(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        novedad.setComentarioResolucion(comentario.trim());

        Novedad guardada = novedadRepository.save(novedad);
        auditoriaService.registrar(actor.usuarioId(), "NOVEDADES", guardada.getId(), "RECHAZAR",
                Map.of("estado", EstadoNovedad.PENDIENTE.name()),
                Map.of("estado", EstadoNovedad.RECHAZADA.name(), "comentario", guardada.getComentarioResolucion()));
        return NovedadResponse.from(guardada);
    }

    @Transactional
    public NovedadResponse cancelar(Long id, AuthenticatedUser actor) {
        Novedad novedad = novedadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Novedad no encontrada con ID: " + id));
        boolean esPropio = novedad.getEmpleado().getUsuario() != null
                && novedad.getEmpleado().getUsuario().getId().equals(actor.usuarioId());
        if (!esPropio) {
            throw new AccessDeniedException("Solo el empleado solicitante puede cancelar su propia novedad.");
        }
        if (novedad.getEstado() != EstadoNovedad.PENDIENTE) {
            throw new BusinessConflictException("Solo se pueden cancelar novedades mientras estén en estado PENDIENTE.");
        }

        novedad.setEstado(EstadoNovedad.CANCELADA);
        novedad.setFechaResolucion(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        Novedad guardada = novedadRepository.save(novedad);

        auditoriaService.registrar(actor.usuarioId(), "NOVEDADES", guardada.getId(), "CANCELAR",
                Map.of("estado", EstadoNovedad.PENDIENTE.name()),
                Map.of("estado", EstadoNovedad.CANCELADA.name()));
        return NovedadResponse.from(guardada);
    }

    private int sincronizarAsistenciaJustificada(Novedad novedad) {
        if (!novedad.getTipoNovedad().isJustificaAusencia()) {
            return 0;
        }
        LocalDate inicio = novedad.getFechaInicio();
        LocalDate fin = novedad.getFechaFin();
        Long empleadoId = novedad.getEmpleado().getId();

        Set<LocalDate> festivos = diaFestivoRepository
                .findByActivoTrueAndFechaBetweenOrderByFechaAsc(inicio, fin)
                .stream()
                .map(DiaFestivo::getFecha)
                .collect(Collectors.toSet());

        int sincronizados = 0;
        for (LocalDate fecha = inicio; !fecha.isAfter(fin); fecha = fecha.plusDays(1)) {
            if (festivos.contains(fecha)) {
                continue;
            }
            List<EmpleadoTurno> turnos = empleadoTurnoRepository.findVigentesEnFecha(empleadoId, fecha);
            if (turnos.isEmpty()) {
                continue;
            }
            Turno turno = turnos.get(0).getTurno();
            short diaSemana = (short) fecha.getDayOfWeek().getValue();
            if (!turno.getDiasLaborables().contains(diaSemana)) {
                continue;
            }

            LocalDate fechaFinal = fecha;
            AsistenciaDiaria asistencia = asistenciaRepository.findByEmpleadoIdAndFecha(empleadoId, fechaFinal)
                    .orElseGet(() -> {
                        AsistenciaDiaria nueva = new AsistenciaDiaria();
                        nueva.setEmpleado(novedad.getEmpleado());
                        nueva.setFecha(fechaFinal);
                        nueva.setTurno(turno);
                        return nueva;
                    });
            asistencia.setEstado(EstadoAsistencia.JUSTIFICADO);
            asistencia.setMinutosRetardo(0);
            asistencia.setNovedadId(novedad.getId());
            asistencia.setObservaciones("Justificado por " + novedad.getTipoNovedad().getNombre());
            asistenciaRepository.save(asistencia);
            sincronizados++;
        }
        return sincronizados;
    }

    private Novedad buscarConPermisoLectura(Long id, AuthenticatedUser actor) {
        Novedad novedad = novedadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Novedad no encontrada con ID: " + id));
        if (actor.rol() == RolUsuario.ADMIN_RRHH || actor.rol() == RolUsuario.ADMIN_SISTEMA) {
            return novedad;
        }
        boolean esPropio = novedad.getEmpleado().getUsuario() != null
                && novedad.getEmpleado().getUsuario().getId().equals(actor.usuarioId());
        if (esPropio) {
            return novedad;
        }
        if (actor.rol() == RolUsuario.SUPERVISOR) {
            List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (depIds.contains(novedad.getEmpleado().getDepartamento().getId())) {
                return novedad;
            }
        }
        throw new AccessDeniedException("No tienes permisos para acceder a esta novedad.");
    }

    private Novedad buscarConPermisoResolucion(Long id, AuthenticatedUser actor) {
        Novedad novedad = novedadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Novedad no encontrada con ID: " + id));
        if (actor.rol() == RolUsuario.ADMIN_RRHH) {
            return novedad;
        }
        if (actor.rol() == RolUsuario.SUPERVISOR) {
            boolean esPropio = novedad.getEmpleado().getUsuario() != null
                    && novedad.getEmpleado().getUsuario().getId().equals(actor.usuarioId());
            if (esPropio) {
                throw new AccessDeniedException("Un supervisor no puede aprobar ni rechazar su propia solicitud de novedad.");
            }
            List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (!depIds.contains(novedad.getEmpleado().getDepartamento().getId())) {
                throw new AccessDeniedException("No supervisas el departamento de este empleado.");
            }
            return novedad;
        }
        throw new AccessDeniedException("No tienes permisos para resolver novedades.");
    }

    private AlcanceNovedad resolverAlcance(AuthenticatedUser actor) {
        if (actor.rol() == RolUsuario.ADMIN_RRHH || actor.rol() == RolUsuario.ADMIN_SISTEMA) {
            return new AlcanceNovedad(null, null, -1L, false);
        }
        Long empId = empleadoRepository.findByUsuarioId(actor.usuarioId())
                .map(Empleado::getId)
                .orElse(null);
        if (actor.rol() == RolUsuario.EMPLEADO) {
            if (empId == null) {
                return new AlcanceNovedad(null, null, -1L, true);
            }
            return new AlcanceNovedad(empId, null, empId, false);
        }
        // SUPERVISOR: sus departamentos supervisados + sus propias solicitudes
        List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                .stream().map(Departamento::getId).toList();
        if (depIds.isEmpty()) {
            if (empId == null) {
                return new AlcanceNovedad(null, null, -1L, true);
            }
            return new AlcanceNovedad(empId, null, empId, false);
        }
        return new AlcanceNovedad(null, depIds, empId != null ? empId : -1L, false);
    }

    private record AlcanceNovedad(Long soloEmpleadoId, List<Long> alcanceDepartamentoIds, Long propioEmpleadoId, boolean sinResultados) {}
}
