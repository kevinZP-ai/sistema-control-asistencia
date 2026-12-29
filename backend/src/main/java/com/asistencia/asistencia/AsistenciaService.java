package com.asistencia.asistencia;

import com.asistencia.asistencia.dto.*;
import com.asistencia.auditoria.AuditoriaService;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.auth.Usuario;
import com.asistencia.auth.UsuarioRepository;
import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.common.enums.EstadoEmpleado;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.common.enums.TipoMarcacion;
import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.BusinessConflictException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.departamento.Departamento;
import com.asistencia.departamento.DepartamentoRepository;
import com.asistencia.empleado.Empleado;
import com.asistencia.empleado.EmpleadoRepository;
import com.asistencia.festivo.DiaFestivo;
import com.asistencia.festivo.DiaFestivoRepository;
import com.asistencia.turno.EmpleadoTurno;
import com.asistencia.turno.EmpleadoTurnoRepository;
import com.asistencia.turno.Turno;
import com.asistencia.turno.dto.TurnoResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AsistenciaService {

    private final AsistenciaDiariaRepository asistenciaRepository;
    private final MarcacionRepository marcacionRepository;
    private final EmpleadoRepository empleadoRepository;
    private final EmpleadoTurnoRepository empleadoTurnoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final DiaFestivoRepository diaFestivoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;
    private final long cooldownSeconds;

    public AsistenciaService(
            AsistenciaDiariaRepository asistenciaRepository,
            MarcacionRepository marcacionRepository,
            EmpleadoRepository empleadoRepository,
            EmpleadoTurnoRepository empleadoTurnoRepository,
            DepartamentoRepository departamentoRepository,
            DiaFestivoRepository diaFestivoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService,
            JdbcTemplate jdbcTemplate,
            Clock clock,
            @Value("${app.asistencia.cooldown-seconds:60}") long cooldownSeconds
    ) {
        this.asistenciaRepository = asistenciaRepository;
        this.marcacionRepository = marcacionRepository;
        this.empleadoRepository = empleadoRepository;
        this.empleadoTurnoRepository = empleadoTurnoRepository;
        this.departamentoRepository = departamentoRepository;
        this.diaFestivoRepository = diaFestivoRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
        this.cooldownSeconds = cooldownSeconds;
    }

    @Transactional
    public MarcacionResponse registrarMarcacion(RegistrarMarcacionRequest request, AuthenticatedUser actor) {
        Empleado empleado = empleadoRepository.findByUsuarioId(actor.usuarioId())
                .orElseThrow(() -> new BusinessConflictException("Tu cuenta no tiene un perfil de empleado asociado para registrar marcaciones."));
        if (empleado.getEstado() != EstadoEmpleado.ACTIVO) {
            throw new BusinessConflictException("Solo los empleados en estado ACTIVO pueden registrar marcaciones.");
        }

        OffsetDateTime ahora = OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        LocalDate hoy = ahora.toLocalDate();
        TipoMarcacion tipo = request.tipo();

        // 1. Validar enfriamiento de 60 segundos sobre el mismo tipo ANTES de la regla diaria
        if (cooldownSeconds > 0) {
            List<Marcacion> recientes = marcacionRepository.findRecientesPorEmpleadoYTipo(
                    empleado.getId(), tipo, ahora.minusSeconds(cooldownSeconds)
            );
            if (!recientes.isEmpty()) {
                long transcurridos = Duration.between(recientes.get(0).getFechaHoraRegistro(), ahora).toSeconds();
                long restante = Math.max(1, cooldownSeconds - Math.max(0, transcurridos));
                throw new BusinessConflictException(
                        "Ya registraste una marcación de " + tipo.name() + " hace menos de "
                                + cooldownSeconds + " segundos. Espera " + restante + " s antes de reintentar."
                );
            }
        }

        Turno turno = buscarTurnoVigente(empleado.getId(), hoy);
        AsistenciaDiaria asistencia = asistenciaRepository.findByEmpleadoIdAndFecha(empleado.getId(), hoy).orElse(null);

        if (tipo == TipoMarcacion.ENTRADA) {
            if (asistencia != null && asistencia.getFechaHoraEntrada() != null) {
                throw new BusinessConflictException("Ya registraste tu entrada para la jornada de hoy.");
            }
            if (asistencia == null) {
                asistencia = new AsistenciaDiaria();
                asistencia.setEmpleado(empleado);
                asistencia.setFecha(hoy);
                asistencia.setTurno(turno);
            }
            asistencia.setFechaHoraEntrada(ahora);
            recalcularJornada(asistencia, asistencia.getTurno());
        } else {
            if (asistencia == null || asistencia.getFechaHoraEntrada() == null) {
                throw new BusinessConflictException("No puedes registrar SALIDA sin una ENTRADA previa en la jornada vigente.");
            }
            if (asistencia.getFechaHoraSalida() != null) {
                throw new BusinessConflictException("Ya registraste tu salida para la jornada de hoy.");
            }
            asistencia.setFechaHoraSalida(ahora);
            recalcularJornada(asistencia, asistencia.getTurno());
        }

        AsistenciaDiaria asistenciaGuardada = asistenciaRepository.saveAndFlush(asistencia);
        Usuario usuario = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));

        Marcacion marcacion = new Marcacion();
        marcacion.setAsistenciaDiaria(asistenciaGuardada);
        marcacion.setTipo(tipo);
        marcacion.setFechaHoraRegistro(ahora);
        marcacion.setOrigen(request.origen() != null && !request.origen().isBlank() ? request.origen().trim().toUpperCase() : "WEB");
        marcacion.setIpOrigen(resolverIpActual());
        marcacion.setEsAjuste(false);
        marcacion.setRegistradoPor(usuario);

        Marcacion marcacionGuardada = marcacionRepository.save(marcacion);
        return MarcacionResponse.from(marcacionGuardada, asistenciaGuardada);
    }

    @Transactional
    public AsistenciaDiariaResponse registrarAjuste(AjusteMarcacionRequest request, AuthenticatedUser actor) {
        String motivo = request.motivoAjuste() != null ? request.motivoAjuste().trim() : "";
        if (motivo.length() < 10) {
            throw new BadRequestException("El motivo del ajuste debe tener al menos 10 caracteres.");
        }

        LocalDate fechaRegistro = request.fechaHoraRegistro().atZoneSameInstant(clock.getZone()).toLocalDate();
        if (!fechaRegistro.equals(request.fecha())) {
            throw new BadRequestException("La fecha y hora exacta del ajuste debe corresponder a la misma fecha de la jornada.");
        }

        Empleado empleado = empleadoRepository.findById(request.empleadoId())
                .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado con ID: " + request.empleadoId()));
        Turno turno = buscarTurnoVigente(empleado.getId(), request.fecha());

        Optional<AsistenciaDiaria> existenteOpt = asistenciaRepository.findByEmpleadoIdAndFecha(empleado.getId(), request.fecha());
        if (request.tipo() == TipoMarcacion.SALIDA
                && (existenteOpt.isEmpty() || existenteOpt.get().getFechaHoraEntrada() == null)) {
            throw new BusinessConflictException("No se puede registrar un ajuste de SALIDA sin una ENTRADA previa en la jornada.");
        }

        AsistenciaDiaria asistencia = existenteOpt.orElseGet(() -> {
            AsistenciaDiaria nueva = new AsistenciaDiaria();
            nueva.setEmpleado(empleado);
            nueva.setFecha(request.fecha());
            nueva.setTurno(turno);
            nueva.setEstado(EstadoAsistencia.PRESENTE);
            return asistenciaRepository.saveAndFlush(nueva);
        });
        boolean eraIncompleto = asistencia.getEstado() == EstadoAsistencia.INCOMPLETO;

        if (request.marcacionCorregidaId() != null) {
            Marcacion original = marcacionRepository.findById(request.marcacionCorregidaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Marcación original no encontrada con ID: " + request.marcacionCorregidaId()));
            if (!original.getAsistenciaDiaria().getId().equals(asistencia.getId())) {
                throw new BadRequestException("La marcación corregida no pertenece a la jornada indicada.");
            }
        }

        Map<String, Object> estadoAnterior = new LinkedHashMap<>();
        estadoAnterior.put("estado", asistencia.getEstado() != null ? asistencia.getEstado().name() : null);
        estadoAnterior.put("fechaHoraEntrada", asistencia.getFechaHoraEntrada() != null ? asistencia.getFechaHoraEntrada().toString() : null);
        estadoAnterior.put("fechaHoraSalida", asistencia.getFechaHoraSalida() != null ? asistencia.getFechaHoraSalida().toString() : null);
        estadoAnterior.put("minutosRetardo", asistencia.getMinutosRetardo());

        Usuario autorizador = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));

        Marcacion ajuste = new Marcacion();
        ajuste.setAsistenciaDiaria(asistencia);
        ajuste.setTipo(request.tipo());
        ajuste.setFechaHoraRegistro(request.fechaHoraRegistro().truncatedTo(ChronoUnit.SECONDS));
        ajuste.setOrigen("AJUSTE_RRHH");
        ajuste.setIpOrigen(resolverIpActual());
        ajuste.setEsAjuste(true);
        ajuste.setMarcacionCorregidaId(request.marcacionCorregidaId());
        ajuste.setRegistradoPor(autorizador);
        ajuste.setMotivoAjuste(motivo);
        Marcacion ajusteGuardado = marcacionRepository.saveAndFlush(ajuste);

        // Recalcular tomando la última marcación registrada (mayor ID) de cada tipo, sin borrar originales
        marcacionRepository.findTopByAsistenciaDiariaIdAndTipoOrderByIdDesc(asistencia.getId(), TipoMarcacion.ENTRADA)
                .ifPresent(m -> asistencia.setFechaHoraEntrada(m.getFechaHoraRegistro()));
        marcacionRepository.findTopByAsistenciaDiariaIdAndTipoOrderByIdDesc(asistencia.getId(), TipoMarcacion.SALIDA)
                .ifPresent(m -> asistencia.setFechaHoraSalida(m.getFechaHoraRegistro()));

        asistencia.setObservaciones(null);
        recalcularJornada(asistencia, asistencia.getTurno());
        if (eraIncompleto && asistencia.getFechaHoraSalida() == null) {
            asistencia.setEstado(EstadoAsistencia.INCOMPLETO);
        }
        String nota = "Ajuste auditado (" + request.tipo().name() + "): " + motivo;
        if (asistencia.getObservaciones() != null && !asistencia.getObservaciones().isBlank()) {
            asistencia.setObservaciones(nota + " · " + asistencia.getObservaciones());
        } else {
            asistencia.setObservaciones(nota);
        }
        AsistenciaDiaria guardada = asistenciaRepository.saveAndFlush(asistencia);

        Map<String, Object> estadoNuevo = new LinkedHashMap<>();
        estadoNuevo.put("marcacionAjusteId", ajusteGuardado.getId());
        estadoNuevo.put("tipo", request.tipo().name());
        estadoNuevo.put("estado", guardada.getEstado().name());
        estadoNuevo.put("minutosRetardo", guardada.getMinutosRetardo());
        estadoNuevo.put("minutosTrabajados", guardada.getMinutosTrabajados());
        estadoNuevo.put("motivo", motivo);

        auditoriaService.registrar(actor.usuarioId(), "MARCACIONES", ajusteGuardado.getId(), "AJUSTAR_MARCACION",
                estadoAnterior, estadoNuevo);
        return AsistenciaDiariaResponse.from(guardada);
    }

    @Transactional
    public CierreDiarioResponse ejecutarCierreDiario(LocalDate fechaParam, AuthenticatedUser actor) {
        LocalDate fecha = (fechaParam != null) ? fechaParam : LocalDate.now(clock);
        Optional<DiaFestivo> festivoOpt = diaFestivoRepository.findByFechaAndActivoTrue(fecha);
        if (festivoOpt.isPresent()) {
            return new CierreDiarioResponse(fecha, true, festivoOpt.get().getNombre(), 0, 0, 0, 0);
        }

        List<Empleado> vigentes = empleadoRepository.findVigentesEnRango(fecha, fecha, null, null, null);
        short diaSemana = (short) fecha.getDayOfWeek().getValue();

        int evaluados = 0;
        int incompletos = 0;
        int justificados = 0;
        int ausentes = 0;

        for (Empleado emp : vigentes) {
            if (emp.getEstado() != EstadoEmpleado.ACTIVO) {
                continue;
            }
            List<EmpleadoTurno> turnos = empleadoTurnoRepository.findVigentesEnFecha(emp.getId(), fecha);
            if (turnos.isEmpty()) {
                continue;
            }
            Turno turno = turnos.get(0).getTurno();
            if (!turno.getDiasLaborables().contains(diaSemana)) {
                continue;
            }
            evaluados++;

            Optional<AsistenciaDiaria> existenteOpt = asistenciaRepository.findByEmpleadoIdAndFecha(emp.getId(), fecha);
            if (existenteOpt.isPresent()) {
                AsistenciaDiaria existente = existenteOpt.get();
                if (existente.getFechaHoraEntrada() != null && existente.getFechaHoraSalida() == null
                        && existente.getEstado() != EstadoAsistencia.INCOMPLETO) {
                    existente.setEstado(EstadoAsistencia.INCOMPLETO);
                    existente.setObservaciones("Cierre diario sin marcación de salida");
                    asistenciaRepository.save(existente);
                    incompletos++;
                }
                continue;
            }

            Long novedadJustificanteId = buscarNovedadAprobadaJustificante(emp.getId(), fecha);
            AsistenciaDiaria nueva = new AsistenciaDiaria();
            nueva.setEmpleado(emp);
            nueva.setFecha(fecha);
            nueva.setTurno(turno);
            nueva.setMinutosRetardo(0);
            nueva.setMinutosTrabajados(0);
            if (novedadJustificanteId != null) {
                nueva.setEstado(EstadoAsistencia.JUSTIFICADO);
                nueva.setNovedadId(novedadJustificanteId);
                nueva.setObservaciones("Justificado automáticamente por novedad aprobada");
                justificados++;
            } else {
                nueva.setEstado(EstadoAsistencia.AUSENTE);
                nueva.setObservaciones("Cierre diario sin registro de asistencia ni novedad aprobada");
                ausentes++;
            }
            asistenciaRepository.save(nueva);
        }

        auditoriaService.registrar(
                actor != null ? actor.usuarioId() : null,
                "ASISTENCIA_DIARIA",
                null,
                "CIERRE_DIARIO",
                null,
                Map.of(
                        "fecha", fecha.toString(),
                        "evaluados", evaluados,
                        "incompletos", incompletos,
                        "justificados", justificados,
                        "ausentes", ausentes
                )
        );
        return new CierreDiarioResponse(fecha, false, null, evaluados, incompletos, justificados, ausentes);
    }

    @Transactional(readOnly = true)
    public MiResumenAsistenciaResponse obtenerMiResumen(AuthenticatedUser actor) {
        Empleado empleado = empleadoRepository.findByUsuarioId(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("No tienes un perfil de empleado asociado."));

        OffsetDateTime ahora = OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        LocalDate hoy = ahora.toLocalDate();

        Optional<DiaFestivo> festivoOpt = diaFestivoRepository.findByFechaAndActivoTrue(hoy);
        List<EmpleadoTurno> turnosHoy = empleadoTurnoRepository.findVigentesEnFecha(empleado.getId(), hoy);
        Turno turnoHoy = turnosHoy.isEmpty() ? null : turnosHoy.get(0).getTurno();
        boolean hoyEsLaborable = turnoHoy != null
                && turnoHoy.getDiasLaborables().contains((short) hoy.getDayOfWeek().getValue())
                && festivoOpt.isEmpty();

        AsistenciaDiariaResponse jornadaHoy = asistenciaRepository.findByEmpleadoIdAndFecha(empleado.getId(), hoy)
                .map(AsistenciaDiariaResponse::from)
                .orElse(null);

        long cooldownEntrada = calcularCooldownRestante(empleado.getId(), TipoMarcacion.ENTRADA, ahora);
        long cooldownSalida = calcularCooldownRestante(empleado.getId(), TipoMarcacion.SALIDA, ahora);

        LocalDate inicioMes = hoy.withDayOfMonth(1);
        List<AsistenciaDiaria> delMes = asistenciaRepository.findByEmpleadoIdAndFechaBetweenOrderByFechaDesc(
                empleado.getId(), inicioMes, hoy);
        long diasAsistidos = delMes.stream().filter(a -> a.getFechaHoraEntrada() != null).count();
        long retardos = delMes.stream().filter(a -> a.getMinutosRetardo() > 0).count();
        long ausencias = delMes.stream().filter(a -> a.getEstado() == EstadoAsistencia.AUSENTE).count();
        long novedadesAprobadas = contarNovedadesAprobadasMes(empleado.getId(), inicioMes, hoy);

        List<AsistenciaDiariaResponse> ultimas = asistenciaRepository
                .findTop5ByEmpleadoIdAndFechaLessThanOrderByFechaDesc(empleado.getId(), hoy)
                .stream()
                .map(AsistenciaDiariaResponse::from)
                .toList();

        return new MiResumenAsistenciaResponse(
                empleado.getId(),
                empleado.getCodigoEmpleado(),
                empleado.getNombres() + " " + empleado.getApellidos(),
                empleado.getCargo(),
                empleado.getDepartamento().getNombre(),
                turnoHoy != null ? TurnoResponse.from(turnoHoy) : null,
                hoyEsLaborable,
                festivoOpt.isPresent(),
                festivoOpt.map(DiaFestivo::getNombre).orElse(null),
                jornadaHoy,
                cooldownEntrada,
                cooldownSalida,
                new MiResumenAsistenciaResponse.ResumenMesDto(
                        hoy.getYear(), hoy.getMonthValue(), diasAsistidos, retardos, ausencias, novedadesAprobadas
                ),
                ultimas
        );
    }

    @Transactional(readOnly = true)
    public Page<AsistenciaDiariaResponse> obtenerMiHistorial(LocalDate desde, LocalDate hasta, Pageable pageable, AuthenticatedUser actor) {
        Empleado empleado = empleadoRepository.findByUsuarioId(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("No tienes un perfil de empleado asociado."));
        LocalDate hoy = LocalDate.now(clock);
        LocalDate fechaHasta = (hasta != null) ? hasta : hoy;
        LocalDate fechaDesde = (desde != null) ? desde : fechaHasta.minusDays(30);
        if (fechaHasta.isBefore(fechaDesde)) {
            throw new BadRequestException("La fecha 'hasta' no puede ser anterior a 'desde'.");
        }
        return asistenciaRepository.findByEmpleadoIdAndFechaBetweenOrderByFechaDesc(
                empleado.getId(), fechaDesde, fechaHasta, pageable
        ).map(AsistenciaDiariaResponse::from);
    }

    @Transactional(readOnly = true)
    public PanelDiarioResponse obtenerPanelDiario(
            LocalDate fechaParam, Long departamentoId, EstadoAsistencia estadoFiltro, String q, AuthenticatedUser actor
    ) {
        LocalDate fecha = (fechaParam != null) ? fechaParam : LocalDate.now(clock);
        List<Long> alcanceDepartamentos = null;
        if (actor.rol() == RolUsuario.SUPERVISOR) {
            alcanceDepartamentos = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (alcanceDepartamentos.isEmpty()) {
                return panelVacio(fecha);
            }
            if (departamentoId != null && !alcanceDepartamentos.contains(departamentoId)) {
                throw new AccessDeniedException("No tienes permisos para consultar ese departamento.");
            }
        }

        Optional<DiaFestivo> festivoOpt = diaFestivoRepository.findByFechaAndActivoTrue(fecha);
        List<Empleado> empleadosVigentes = empleadoRepository.findVigentesEnRango(
                fecha, fecha, alcanceDepartamentos, departamentoId, null);

        Map<Long, AsistenciaDiaria> asistenciaPorEmp = asistenciaRepository
                .findByFechaAndAlcance(fecha, alcanceDepartamentos, departamentoId)
                .stream()
                .collect(Collectors.toMap(a -> a.getEmpleado().getId(), Function.identity(), (a, b) -> a));

        Map<Long, Turno> turnoPorEmp = new HashMap<>();
        if (!empleadosVigentes.isEmpty()) {
            List<Long> ids = empleadosVigentes.stream().map(Empleado::getId).toList();
            for (EmpleadoTurno et : empleadoTurnoRepository.findVigentesEnRangoParaEmpleados(ids, fecha, fecha)) {
                turnoPorEmp.putIfAbsent(et.getEmpleado().getId(), et.getTurno());
            }
        }

        long presentes = 0;
        long retardos = 0;
        long ausentes = 0;
        long justificados = 0;
        long incompletos = 0;
        long salidasAnticipadas = 0;
        long sinRegistro = 0;
        long entradasATiempo = 0;

        long entradasConRetardo = 0;
        List<PanelDiarioResponse.PanelDiarioRegistroItem> todos = new ArrayList<>();
        for (Empleado emp : empleadosVigentes) {
            AsistenciaDiaria a = asistenciaPorEmp.get(emp.getId());
            Turno turno = (a != null) ? a.getTurno() : turnoPorEmp.get(emp.getId());

            if (a == null) {
                sinRegistro++;
            } else {
                if (a.getFechaHoraEntrada() != null) {
                    if (a.getMinutosRetardo() == 0) {
                        entradasATiempo++;
                    } else {
                        entradasConRetardo++;
                    }
                }
                switch (a.getEstado()) {
                    case PRESENTE -> presentes++;
                    case RETARDO -> retardos++;
                    case AUSENTE -> ausentes++;
                    case JUSTIFICADO -> justificados++;
                    case INCOMPLETO -> incompletos++;
                    case SALIDA_ANTICIPADA -> salidasAnticipadas++;
                }
            }

            todos.add(new PanelDiarioResponse.PanelDiarioRegistroItem(
                    a != null ? a.getId() : null,
                    emp.getId(),
                    emp.getCodigoEmpleado(),
                    emp.getNombres() + " " + emp.getApellidos(),
                    emp.getCargo(),
                    emp.getDepartamento().getId(),
                    emp.getDepartamento().getNombre(),
                    turno != null ? turno.getNombre() : "Sin turno asignado",
                    turno != null ? turno.getHoraEntrada() : null,
                    turno != null ? turno.getHoraSalida() : null,
                    a != null ? a.getFechaHoraEntrada() : null,
                    a != null ? a.getFechaHoraSalida() : null,
                    a != null ? a.getMinutosRetardo() : 0,
                    a != null ? a.getMinutosTrabajados() : 0,
                    a != null ? a.getEstado() : null,
                    a != null ? a.getNovedadId() : null,
                    a != null ? a.getObservaciones() : null
            ));
        }

        String filtroTexto = (q != null && !q.isBlank()) ? q.trim().toLowerCase() : null;
        List<PanelDiarioResponse.PanelDiarioRegistroItem> filtrados = todos.stream()
                .filter(item -> estadoFiltro == null || item.estado() == estadoFiltro)
                .filter(item -> filtroTexto == null
                        || item.nombreCompleto().toLowerCase().contains(filtroTexto)
                        || item.codigoEmpleado().toLowerCase().contains(filtroTexto)
                        || item.departamentoNombre().toLowerCase().contains(filtroTexto))
                .toList();

        long denomPuntualidad = entradasATiempo + entradasConRetardo;
        double puntualidad = denomPuntualidad == 0
                ? 0.0
                : Math.round((entradasATiempo * 1000.0) / denomPuntualidad) / 10.0;

        long novedadesPendientes = contarNovedadesPendientes(alcanceDepartamentos, departamentoId);

        return new PanelDiarioResponse(
                fecha,
                festivoOpt.isPresent(),
                festivoOpt.map(DiaFestivo::getNombre).orElse(null),
                empleadosVigentes.size(),
                presentes,
                retardos,
                ausentes,
                justificados,
                incompletos,
                salidasAnticipadas,
                sinRegistro,
                puntualidad,
                novedadesPendientes,
                filtrados
        );
    }

    @Transactional(readOnly = true)
    public List<MarcacionResponse> listarMarcacionesDeJornada(Long asistenciaId, AuthenticatedUser actor) {
        AsistenciaDiaria asistencia = asistenciaRepository.findById(asistenciaId)
                .orElseThrow(() -> new ResourceNotFoundException("Jornada de asistencia no encontrada con ID: " + asistenciaId));
        Empleado emp = asistencia.getEmpleado();
        boolean esPropio = emp.getUsuario() != null && emp.getUsuario().getId().equals(actor.usuarioId());

        if (actor.rol() == RolUsuario.EMPLEADO && !esPropio) {
            throw new AccessDeniedException("Solo puedes consultar tus propias marcaciones.");
        }
        if (actor.rol() == RolUsuario.SUPERVISOR && !esPropio) {
            List<Long> depIds = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (!depIds.contains(emp.getDepartamento().getId())) {
                throw new AccessDeniedException("No supervisas el departamento de este empleado.");
            }
        }

        return marcacionRepository.findByAsistenciaDiariaIdOrderByIdAsc(asistenciaId)
                .stream()
                .map(m -> MarcacionResponse.from(m, asistencia))
                .toList();
    }

    public void recalcularJornada(AsistenciaDiaria asistencia, Turno turno) {
        ZoneId zona = clock.getZone();
        if (asistencia.getFechaHoraEntrada() != null) {
            LocalTime horaEntradaReg = asistencia.getFechaHoraEntrada()
                    .atZoneSameInstant(zona).toLocalTime().truncatedTo(ChronoUnit.SECONDS);
            if (!horaEntradaReg.isAfter(turno.getHoraEntrada())) {
                asistencia.setMinutosRetardo(0);
                asistencia.setEstado(EstadoAsistencia.PRESENTE);
            } else {
                long segundosTarde = Duration.between(turno.getHoraEntrada(), horaEntradaReg).toSeconds();
                asistencia.setMinutosRetardo((int) Math.max(1, (segundosTarde + 59) / 60));
                asistencia.setEstado(EstadoAsistencia.RETARDO);
            }
        }

        if (asistencia.getFechaHoraEntrada() != null && asistencia.getFechaHoraSalida() != null) {
            if (asistencia.getFechaHoraSalida().isBefore(asistencia.getFechaHoraEntrada())) {
                throw new BadRequestException("La fecha/hora de salida no puede ser anterior a la entrada.");
            }
            long minutos = Duration.between(asistencia.getFechaHoraEntrada(), asistencia.getFechaHoraSalida()).toMinutes();
            asistencia.setMinutosTrabajados((int) Math.max(0, minutos));

            LocalTime horaSalidaReg = asistencia.getFechaHoraSalida()
                    .atZoneSameInstant(zona).toLocalTime().truncatedTo(ChronoUnit.SECONDS);
            if (horaSalidaReg.isBefore(turno.getHoraSalida())) {
                if (asistencia.getEstado() == EstadoAsistencia.PRESENTE) {
                    asistencia.setEstado(EstadoAsistencia.SALIDA_ANTICIPADA);
                } else if (asistencia.getEstado() == EstadoAsistencia.RETARDO) {
                    String prev = asistencia.getObservaciones();
                    if (prev == null || !prev.contains("Salida anticipada")) {
                        asistencia.setObservaciones(prev == null || prev.isBlank()
                                ? "Salida anticipada" : prev + " · Salida anticipada");
                    }
                }
            }
        } else {
            asistencia.setMinutosTrabajados(0);
        }
    }

    private Turno buscarTurnoVigente(Long empleadoId, LocalDate fecha) {
        List<EmpleadoTurno> vigentes = empleadoTurnoRepository.findVigentesEnFecha(empleadoId, fecha);
        if (vigentes.isEmpty()) {
            throw new BusinessConflictException("El empleado no tiene un turno vigente asignado para la fecha " + fecha + ".");
        }
        return vigentes.get(0).getTurno();
    }

    private long calcularCooldownRestante(Long empleadoId, TipoMarcacion tipo, OffsetDateTime ahora) {
        if (cooldownSeconds <= 0) {
            return 0;
        }
        List<Marcacion> recientes = marcacionRepository.findRecientesPorEmpleadoYTipo(
                empleadoId, tipo, ahora.minusSeconds(cooldownSeconds));
        if (recientes.isEmpty()) {
            return 0;
        }
        long transcurridos = Duration.between(recientes.get(0).getFechaHoraRegistro(), ahora).toSeconds();
        return Math.max(0, cooldownSeconds - Math.max(0, transcurridos));
    }

    private Long buscarNovedadAprobadaJustificante(Long empleadoId, LocalDate fecha) {
        List<Long> ids = jdbcTemplate.queryForList("""
                SELECT n.id
                FROM novedades n
                JOIN tipos_novedad tn ON tn.id = n.tipo_novedad_id
                WHERE n.empleado_id = ?
                  AND n.estado = 'APROBADA'
                  AND tn.justifica_ausencia = TRUE
                  AND n.fecha_inicio <= ?
                  AND n.fecha_fin >= ?
                ORDER BY n.id DESC
                LIMIT 1
                """, Long.class, empleadoId, fecha, fecha);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private long contarNovedadesAprobadasMes(Long empleadoId, LocalDate inicioMes, LocalDate finMes) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM novedades
                WHERE empleado_id = ?
                  AND estado = 'APROBADA'
                  AND fecha_fin >= ?
                  AND fecha_inicio <= ?
                """, Long.class, empleadoId, inicioMes, finMes);
        return count != null ? count : 0L;
    }

    private long contarNovedadesPendientes(List<Long> alcanceDepartamentos, Long departamentoId) {
        if (departamentoId != null) {
            Long c = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM novedades n
                    JOIN empleados e ON e.id = n.empleado_id
                    WHERE n.estado = 'PENDIENTE' AND e.departamento_id = ?
                    """, Long.class, departamentoId);
            return c != null ? c : 0L;
        }
        if (alcanceDepartamentos != null) {
            if (alcanceDepartamentos.isEmpty()) {
                return 0L;
            }
            String placeholders = alcanceDepartamentos.stream().map(id -> "?").collect(Collectors.joining(","));
            Long c = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM novedades n JOIN empleados e ON e.id = n.empleado_id " +
                            "WHERE n.estado = 'PENDIENTE' AND e.departamento_id IN (" + placeholders + ")",
                    Long.class,
                    alcanceDepartamentos.toArray()
            );
            return c != null ? c : 0L;
        }
        Long c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM novedades WHERE estado = 'PENDIENTE'", Long.class);
        return c != null ? c : 0L;
    }

    private PanelDiarioResponse panelVacio(LocalDate fecha) {
        Optional<DiaFestivo> festivoOpt = diaFestivoRepository.findByFechaAndActivoTrue(fecha);
        return new PanelDiarioResponse(
                fecha, festivoOpt.isPresent(), festivoOpt.map(DiaFestivo::getNombre).orElse(null),
                0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0, List.of()
        );
    }

    private String resolverIpActual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest req = servletAttrs.getRequest();
            String ip = req.getRemoteAddr();
            if (ip != null && !ip.isBlank()) {
                String limpia = ip.trim();
                return limpia.length() > 64 ? limpia.substring(0, 64) : limpia;
            }
        }
        return null;
    }
}
