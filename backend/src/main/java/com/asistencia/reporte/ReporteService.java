package com.asistencia.reporte;

import com.asistencia.asistencia.AsistenciaDiaria;
import com.asistencia.asistencia.AsistenciaDiariaRepository;
import com.asistencia.auth.AuthenticatedUser;
import com.asistencia.auth.Usuario;
import com.asistencia.auth.UsuarioRepository;
import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.common.enums.RolUsuario;
import com.asistencia.common.enums.TipoReporte;
import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.ResourceNotFoundException;
import com.asistencia.departamento.Departamento;
import com.asistencia.departamento.DepartamentoRepository;
import com.asistencia.empleado.Empleado;
import com.asistencia.empleado.EmpleadoRepository;
import com.asistencia.festivo.DiaFestivo;
import com.asistencia.festivo.DiaFestivoRepository;
import com.asistencia.novedad.Novedad;
import com.asistencia.novedad.NovedadRepository;
import com.asistencia.reporte.dto.*;
import com.asistencia.turno.EmpleadoTurno;
import com.asistencia.turno.EmpleadoTurnoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private static final long MAX_DIAS_RANGO = 366;
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AsistenciaDiariaRepository asistenciaRepository;
    private final NovedadRepository novedadRepository;
    private final EmpleadoRepository empleadoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final EmpleadoTurnoRepository empleadoTurnoRepository;
    private final DiaFestivoRepository diaFestivoRepository;
    private final ReporteGeneradoRepository reporteRepository;
    private final UsuarioRepository usuarioRepository;
    private final OllamaClient ollamaClient;
    private final ReportePdfExporter pdfExporter;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ReporteService(
            AsistenciaDiariaRepository asistenciaRepository,
            NovedadRepository novedadRepository,
            EmpleadoRepository empleadoRepository,
            DepartamentoRepository departamentoRepository,
            EmpleadoTurnoRepository empleadoTurnoRepository,
            DiaFestivoRepository diaFestivoRepository,
            ReporteGeneradoRepository reporteRepository,
            UsuarioRepository usuarioRepository,
            OllamaClient ollamaClient,
            ReportePdfExporter pdfExporter,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.asistenciaRepository = asistenciaRepository;
        this.novedadRepository = novedadRepository;
        this.empleadoRepository = empleadoRepository;
        this.departamentoRepository = departamentoRepository;
        this.empleadoTurnoRepository = empleadoTurnoRepository;
        this.diaFestivoRepository = diaFestivoRepository;
        this.reporteRepository = reporteRepository;
        this.usuarioRepository = usuarioRepository;
        this.ollamaClient = ollamaClient;
        this.pdfExporter = pdfExporter;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReporteAnalisisResponse analizar(
            LocalDate desdeParam,
            LocalDate hastaParam,
            Long departamentoId,
            Long empleadoId,
            TipoReporte tipoReporteParam,
            EstadoAsistencia estadoFiltro,
            int page,
            int size,
            AuthenticatedUser actor
    ) {
        CalculoReporte calc = ejecutarCalculo(desdeParam, hastaParam, departamentoId, empleadoId, tipoReporteParam, estadoFiltro, actor);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int total = calc.detalleCompleto.size();
        int fromIdx = Math.min(safePage * safeSize, total);
        int toIdx = Math.min(fromIdx + safeSize, total);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);

        return new ReporteAnalisisResponse(
                calc.desde,
                calc.hasta,
                calc.tipoReporte,
                calc.diasFestivosExcluidos,
                calc.kpis,
                calc.porDepartamento,
                calc.tendenciaSemanal,
                new ReporteAnalisisResponse.DetallePaginado(
                        calc.detalleCompleto.subList(fromIdx, toIdx),
                        safePage,
                        safeSize,
                        total,
                        totalPages
                )
        );
    }

    @Transactional
    public byte[] exportarCsv(
            LocalDate desdeParam,
            LocalDate hastaParam,
            Long departamentoId,
            Long empleadoId,
            TipoReporte tipoReporteParam,
            EstadoAsistencia estadoFiltro,
            AuthenticatedUser actor
    ) {
        CalculoReporte calc = ejecutarCalculo(desdeParam, hastaParam, departamentoId, empleadoId, tipoReporteParam, estadoFiltro, actor);
        ZoneId zona = clock.getZone();

        StringBuilder sb = new StringBuilder();
        sb.append("Fecha,Codigo,Empleado,Departamento,Turno,EntradaExacta,SalidaExacta,MinutosRetardo,MinutosTrabajados,Estado,Novedad,Observaciones\r\n");
        for (ReporteDetalleItem item : calc.detalleCompleto) {
            String entrada = item.fechaHoraEntrada() != null ? item.fechaHoraEntrada().atZoneSameInstant(zona).format(DT_FMT) : "";
            String salida = item.fechaHoraSalida() != null ? item.fechaHoraSalida().atZoneSameInstant(zona).format(DT_FMT) : "";
            sb.append(csvCell(item.fecha().toString())).append(',')
                    .append(csvCell(item.codigoEmpleado())).append(',')
                    .append(csvCell(item.empleadoNombre())).append(',')
                    .append(csvCell(item.departamentoNombre())).append(',')
                    .append(csvCell(item.turnoNombre())).append(',')
                    .append(csvCell(entrada)).append(',')
                    .append(csvCell(salida)).append(',')
                    .append(item.minutosRetardo()).append(',')
                    .append(item.minutosTrabajados()).append(',')
                    .append(csvCell(item.estado().name())).append(',')
                    .append(csvCell(item.tipoNovedadNombre())).append(',')
                    .append(csvCell(item.observaciones())).append("\r\n");
        }

        registrarEnHistorial(calc, departamentoId, empleadoId, estadoFiltro, "CSV", false, null, null, null, actor);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0xEF);
        out.write(0xBB);
        out.write(0xBF);
        byte[] utf8 = sb.toString().getBytes(StandardCharsets.UTF_8);
        out.write(utf8, 0, utf8.length);
        return out.toByteArray();
    }

    @Transactional
    public byte[] exportarPdf(
            LocalDate desdeParam,
            LocalDate hastaParam,
            Long departamentoId,
            Long empleadoId,
            TipoReporte tipoReporteParam,
            EstadoAsistencia estadoFiltro,
            AuthenticatedUser actor
    ) {
        CalculoReporte calc = ejecutarCalculo(desdeParam, hastaParam, departamentoId, empleadoId, tipoReporteParam, estadoFiltro, actor);
        ReporteAnalisisResponse analisis = new ReporteAnalisisResponse(
                calc.desde, calc.hasta, calc.tipoReporte, calc.diasFestivosExcluidos,
                calc.kpis, calc.porDepartamento, calc.tendenciaSemanal,
                new ReporteAnalisisResponse.DetallePaginado(calc.detalleCompleto, 0, Math.max(1, calc.detalleCompleto.size()), calc.detalleCompleto.size(), 1)
        );
        byte[] pdf = pdfExporter.exportar(analisis, calc.detalleCompleto, clock.getZone());
        registrarEnHistorial(calc, departamentoId, empleadoId, estadoFiltro, "PDF", false, null, null, null, actor);
        return pdf;
    }

    @Transactional
    public ResumenIaResponse generarResumenIa(ResumenIaRequest request, AuthenticatedUser actor) {
        TipoReporte tipo = request.tipoReporte() != null ? request.tipoReporte() : TipoReporte.ASISTENCIA;
        String promptUsuario = (request.promptUsuario() != null && !request.promptUsuario().isBlank())
                ? request.promptUsuario().trim()
                : "Genera un resumen ejecutivo de puntualidad, retardos, ausencias y novedades del periodo.";

        CalculoReporte calc = ejecutarCalculo(
                request.desde(), request.hasta(), request.departamentoId(), request.empleadoId(), tipo, null, actor);

        String promptSistema = construirPromptSoloLectura(calc, promptUsuario);
        Optional<String> respuestaLlm = ollamaClient.generarResumen(promptSistema);

        boolean llmDisponible = respuestaLlm.isPresent();
        String modeloUsado = llmDisponible ? ollamaClient.getModel() : "fallback-analitico-local";
        String textoFinal = respuestaLlm.orElseGet(() -> construirResumenDeterministico(calc));

        ReporteGenerado guardado = registrarEnHistorial(
                calc, request.departamentoId(), request.empleadoId(), null,
                "JSON", true, promptUsuario, textoFinal, modeloUsado, actor
        );

        return new ResumenIaResponse(
                guardado.getId(),
                textoFinal,
                modeloUsado,
                llmDisponible,
                calc.kpis,
                guardado.getCreadoEn()
        );
    }

    @Transactional(readOnly = true)
    public Page<ReporteHistorialItem> listarHistorial(Pageable pageable, AuthenticatedUser actor) {
        Page<ReporteGenerado> page = (actor.rol() == RolUsuario.SUPERVISOR)
                ? reporteRepository.findBySolicitadoPorIdOrderByCreadoEnDesc(actor.usuarioId(), pageable)
                : reporteRepository.findAllByOrderByCreadoEnDesc(pageable);
        return page.map(ReporteHistorialItem::from);
    }

    private CalculoReporte ejecutarCalculo(
            LocalDate desdeParam,
            LocalDate hastaParam,
            Long departamentoId,
            Long empleadoId,
            TipoReporte tipoReporteParam,
            EstadoAsistencia estadoFiltro,
            AuthenticatedUser actor
    ) {
        LocalDate hoy = LocalDate.now(clock);
        LocalDate hasta = hastaParam != null ? hastaParam : hoy;
        LocalDate desde = desdeParam != null ? desdeParam : hasta.withDayOfMonth(1);
        TipoReporte tipoReporte = tipoReporteParam != null ? tipoReporteParam : TipoReporte.ASISTENCIA;

        if (hasta.isBefore(desde)) {
            throw new BadRequestException("La fecha 'hasta' no puede ser anterior a 'desde'.");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DIAS_RANGO) {
            throw new BadRequestException("El rango máximo permitido para un reporte es de 366 días.");
        }

        List<Long> alcanceDeps = null;
        if (actor.rol() == RolUsuario.SUPERVISOR) {
            alcanceDeps = departamentoRepository.findBySupervisorUsuarioId(actor.usuarioId())
                    .stream().map(Departamento::getId).toList();
            if (departamentoId != null && !alcanceDeps.contains(departamentoId)) {
                throw new AccessDeniedException("No supervisas el departamento solicitado.");
            }
            if (alcanceDeps.isEmpty()) {
                return calculoVacio(desde, hasta, tipoReporte);
            }
        }

        Set<LocalDate> festivos = diaFestivoRepository.findByActivoTrueAndFechaBetweenOrderByFechaAsc(desde, hasta)
                .stream().map(DiaFestivo::getFecha).collect(Collectors.toSet());

        List<Empleado> empleados = empleadoRepository.findVigentesEnRango(desde, hasta, alcanceDeps, departamentoId, empleadoId);
        List<AsistenciaDiaria> todasAsistencias = asistenciaRepository.findParaReporte(
                desde, hasta, alcanceDeps, departamentoId, empleadoId, null);

        // Jornadas esperadas y cubetas semanales excluyendo festivos y fuera de fecha_ingreso..fecha_retiro
        Map<Long, List<EmpleadoTurno>> turnosPorEmpleado = new HashMap<>();
        if (!empleados.isEmpty()) {
            List<Long> empIds = empleados.stream().map(Empleado::getId).toList();
            for (EmpleadoTurno et : empleadoTurnoRepository.findVigentesEnRangoParaEmpleados(empIds, desde, hasta)) {
                turnosPorEmpleado.computeIfAbsent(et.getEmpleado().getId(), k -> new ArrayList<>()).add(et);
            }
        }

        WeekFields wf = WeekFields.ISO;
        Map<String, Long> esperadasPorSemana = new LinkedHashMap<>();
        Map<String, Long> ausenciasPorSemana = new LinkedHashMap<>();

        long jornadasEsperadas = 0;
        for (Empleado emp : empleados) {
            LocalDate iniEmp = emp.getFechaIngreso().isAfter(desde) ? emp.getFechaIngreso() : desde;
            LocalDate finEmp = (emp.getFechaRetiro() != null && emp.getFechaRetiro().isBefore(hasta)) ? emp.getFechaRetiro() : hasta;
            List<EmpleadoTurno> asignaciones = turnosPorEmpleado.getOrDefault(emp.getId(), List.of());
            for (LocalDate d = iniEmp; !d.isAfter(finEmp); d = d.plusDays(1)) {
                if (festivos.contains(d)) {
                    continue;
                }
                LocalDate dia = d;
                short diaSemana = (short) dia.getDayOfWeek().getValue();
                boolean esLaborable = asignaciones.stream()
                        .filter(et -> !et.getFechaInicio().isAfter(dia) && (et.getFechaFin() == null || !et.getFechaFin().isBefore(dia)))
                        .findFirst()
                        .map(et -> et.getTurno().getDiasLaborables().contains(diaSemana))
                        .orElse(false);
                if (esLaborable) {
                    jornadasEsperadas++;
                    String wkKey = dia.get(wf.weekBasedYear()) + "-W" + String.format("%02d", dia.get(wf.weekOfWeekBasedYear()));
                    esperadasPorSemana.merge(wkKey, 1L, Long::sum);
                    ausenciasPorSemana.putIfAbsent(wkKey, 0L);
                }
            }
        }

        long entradasATiempo = 0;
        long totalPresentes = 0;
        long totalRetardos = 0;
        long totalAusencias = 0;
        long totalJustificados = 0;
        long totalIncompletos = 0;
        long totalSalidasAnticipadas = 0;

        Map<Long, long[]> statsDep = new LinkedHashMap<>();
        Map<Long, String> nombreDep = new LinkedHashMap<>();
        for (Empleado e : empleados) {
            statsDep.putIfAbsent(e.getDepartamento().getId(), new long[]{0, 0, 0}); // [aTiempo, retardos, ausencias]
            nombreDep.putIfAbsent(e.getDepartamento().getId(), e.getDepartamento().getNombre());
        }

        for (AsistenciaDiaria a : todasAsistencias) {
            Long depId = a.getEmpleado().getDepartamento().getId();
            statsDep.putIfAbsent(depId, new long[]{0, 0, 0});
            nombreDep.putIfAbsent(depId, a.getEmpleado().getDepartamento().getNombre());

            if (a.getFechaHoraEntrada() != null) {
                if (a.getMinutosRetardo() == 0) {
                    entradasATiempo++;
                    statsDep.get(depId)[0]++;
                } else {
                    totalRetardos++;
                    statsDep.get(depId)[1]++;
                }
            }
            switch (a.getEstado()) {
                case PRESENTE -> totalPresentes++;
                case RETARDO -> {
                    // Ya contabilizado en totalRetardos/statsDep por minutosRetardo > 0
                }
                case AUSENTE -> {
                    totalAusencias++;
                    statsDep.get(depId)[2]++;
                    String wkKey = a.getFecha().get(wf.weekBasedYear()) + "-W" + String.format("%02d", a.getFecha().get(wf.weekOfWeekBasedYear()));
                    ausenciasPorSemana.merge(wkKey, 1L, Long::sum);
                    esperadasPorSemana.putIfAbsent(wkKey, 0L);
                }
                case JUSTIFICADO -> totalJustificados++;
                case INCOMPLETO -> totalIncompletos++;
                case SALIDA_ANTICIPADA -> totalSalidasAnticipadas++;
            }
        }

        long denomPunt = entradasATiempo + totalRetardos;
        double pctPuntualidad = denomPunt == 0 ? 0.0 : redondear1((entradasATiempo * 100.0) / denomPunt);
        double tasaAusentismo = jornadasEsperadas == 0 ? 0.0 : redondear1((totalAusencias * 100.0) / jornadasEsperadas);

        Map<String, Long> novedadesPorTipo = new LinkedHashMap<>();
        long totalNovedadesAprobadas = 0;
        for (Object[] row : novedadRepository.contarAprobadasPorTipoEnRango(desde, hasta, alcanceDeps, departamentoId, empleadoId)) {
            String nombre = (String) row[0];
            long cnt = (Long) row[1];
            novedadesPorTipo.put(nombre, cnt);
            totalNovedadesAprobadas += cnt;
        }

        ReporteKpisResponse kpis = new ReporteKpisResponse(
                jornadasEsperadas,
                entradasATiempo,
                totalPresentes,
                totalRetardos,
                totalAusencias,
                totalJustificados,
                totalIncompletos,
                totalSalidasAnticipadas,
                pctPuntualidad,
                tasaAusentismo,
                totalNovedadesAprobadas,
                novedadesPorTipo
        );

        List<DepartamentoPuntualidadItem> porDepartamento = new ArrayList<>();
        for (var entry : statsDep.entrySet()) {
            long aTiempo = entry.getValue()[0];
            long ret = entry.getValue()[1];
            long aus = entry.getValue()[2];
            long d = aTiempo + ret;
            double pPunt = d == 0 ? 0.0 : redondear1((aTiempo * 100.0) / d);
            double pRet = d == 0 ? 0.0 : redondear1(100.0 - pPunt);
            porDepartamento.add(new DepartamentoPuntualidadItem(
                    entry.getKey(), nombreDep.get(entry.getKey()), aTiempo, ret, aus, pPunt, pRet
            ));
        }

        List<TendenciaSemanalItem> tendencia = new ArrayList<>();
        List<String> semanas = new ArrayList<>(esperadasPorSemana.keySet());
        Collections.sort(semanas);
        for (int i = 0; i < semanas.size(); i++) {
            String key = semanas.get(i);
            long esp = esperadasPorSemana.getOrDefault(key, 0L);
            long aus = ausenciasPorSemana.getOrDefault(key, 0L);
            double tasa = esp == 0 ? 0.0 : redondear1((aus * 100.0) / esp);
            String label = (i == semanas.size() - 1) ? "Actual" : ("Sem " + (i + 1));
            tendencia.add(new TendenciaSemanalItem(label, esp, aus, tasa));
        }

        // Mapear nombres de novedades vinculadas en lote
        Set<Long> novedadIds = todasAsistencias.stream()
                .map(AsistenciaDiaria::getNovedadId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> nombreNovedadPorId = new HashMap<>();
        if (!novedadIds.isEmpty()) {
            for (Novedad n : novedadRepository.findAllById(novedadIds)) {
                nombreNovedadPorId.put(n.getId(), n.getTipoNovedad().getNombre());
            }
        }

        // Aplicar filtro de tipoReporte y estadoFiltro al detalle
        List<ReporteDetalleItem> detalle = todasAsistencias.stream()
                .filter(a -> switch (tipoReporte) {
                    case ASISTENCIA -> true;
                    case RETARDOS -> a.getFechaHoraEntrada() != null && a.getMinutosRetardo() > 0;
                    case AUSENCIAS -> a.getEstado() == EstadoAsistencia.AUSENTE;
                    case NOVEDADES -> a.getNovedadId() != null || a.getEstado() == EstadoAsistencia.JUSTIFICADO;
                })
                .filter(a -> estadoFiltro == null || a.getEstado() == estadoFiltro)
                .map(a -> new ReporteDetalleItem(
                        a.getId(),
                        a.getEmpleado().getId(),
                        a.getEmpleado().getCodigoEmpleado(),
                        a.getEmpleado().getNombres() + " " + a.getEmpleado().getApellidos(),
                        a.getEmpleado().getDepartamento().getNombre(),
                        a.getFecha(),
                        a.getTurno().getNombre(),
                        a.getFechaHoraEntrada(),
                        a.getFechaHoraSalida(),
                        a.getMinutosRetardo(),
                        a.getMinutosTrabajados(),
                        a.getEstado(),
                        a.getNovedadId() != null ? nombreNovedadPorId.get(a.getNovedadId()) : null,
                        a.getObservaciones()
                ))
                .toList();

        return new CalculoReporte(desde, hasta, tipoReporte, festivos.size(), kpis, porDepartamento, tendencia, detalle);
    }

    private String construirPromptSoloLectura(CalculoReporte calc, String promptUsuario) {
        var k = calc.kpis;
        StringBuilder deps = new StringBuilder();
        for (var d : calc.porDepartamento) {
            deps.append(String.format(Locale.US, "- %s: %.1f%% puntualidad (%d a tiempo, %d retardos, %d ausencias)%n",
                    d.departamentoNombre(), d.porcentajePuntualidad(), d.entradasATiempo(), d.retardos(), d.ausencias()));
        }
        return String.format(Locale.US, """
                Eres el asistente analítico de solo lectura de AsistIA (Sistema de Control de Asistencia).
                Reglas estrictas:
                1. Responde únicamente en español, en 3 a 4 viñetas breves y ejecutivas.
                2. Usa EXCLUSIVAMENTE las cifras verificadas de PostgreSQL suministradas abajo. NO inventes números.
                3. No sugieras acciones destructivas ni modificación directa de base de datos.

                Datos verificados del periodo %s al %s (tipo: %s, festivos excluidos: %d):
                - Jornadas laborables esperadas: %d
                - Puntualidad global: %.1f%% (%d entradas a tiempo, %d retardos sin tolerancia)
                - Ausencias injustificadas: %d (tasa de ausentismo: %.1f%%)
                - Jornadas justificadas por novedad aprobada: %d (novedades aprobadas en rango: %d)
                - Jornadas incompletas (sin salida): %d
                Desglose por departamento:
                %s
                Consulta del usuario: %s
                """,
                calc.desde, calc.hasta, calc.tipoReporte.name(), calc.diasFestivosExcluidos,
                k.jornadasEsperadas(), k.porcentajePuntualidad(), k.entradasATiempo(), k.totalRetardos(),
                k.totalAusencias(), k.tasaAusentismo(), k.totalJustificados(), k.totalNovedadesAprobadas(),
                k.totalIncompletos(), deps, promptUsuario
        );
    }

    private String construirResumenDeterministico(CalculoReporte calc) {
        var k = calc.kpis;
        String depMayorRetardo = calc.porDepartamento.stream()
                .filter(d -> d.retardos() > 0)
                .max(Comparator.comparingLong(DepartamentoPuntualidadItem::retardos))
                .map(d -> String.format(Locale.US, "%s (%d retardo(s), %.1f%% puntualidad)",
                        d.departamentoNombre(), d.retardos(), d.porcentajePuntualidad()))
                .orElse("ningún departamento con retardos registrados");

        return String.format(Locale.US,
                "• Puntualidad del periodo (%s al %s): %.1f%% sobre %d entradas evaluadas (%d a tiempo y %d retardos sin tolerancia).\n"
                        + "• Foco operativo de retardos: %s.\n"
                        + "• Ausentismo injustificado: %d ausencia(s) (%.1f%% sobre %d jornadas esperadas, excluyendo %d día(s) festivo(s)); %d jornada(s) justificada(s) por novedad aprobada y %d incompleta(s).",
                calc.desde, calc.hasta,
                k.porcentajePuntualidad(), (k.entradasATiempo() + k.totalRetardos()), k.entradasATiempo(), k.totalRetardos(),
                depMayorRetardo,
                k.totalAusencias(), k.tasaAusentismo(), k.jornadasEsperadas(), calc.diasFestivosExcluidos,
                k.totalJustificados(), k.totalIncompletos()
        );
    }

    private ReporteGenerado registrarEnHistorial(
            CalculoReporte calc,
            Long departamentoId,
            Long empleadoId,
            EstadoAsistencia estadoFiltro,
            String formato,
            boolean conIa,
            String promptUsuario,
            String resumenIa,
            String modeloIa,
            AuthenticatedUser actor
    ) {
        Usuario usuario = usuarioRepository.findById(actor.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));
        Departamento dep = (departamentoId != null)
                ? departamentoRepository.findById(departamentoId).orElse(null)
                : null;

        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("desde", calc.desde.toString());
        filtros.put("hasta", calc.hasta.toString());
        filtros.put("tipoReporte", calc.tipoReporte.name());
        if (departamentoId != null) filtros.put("departamentoId", departamentoId);
        if (empleadoId != null) filtros.put("empleadoId", empleadoId);
        if (estadoFiltro != null) filtros.put("estado", estadoFiltro.name());

        ReporteGenerado reg = new ReporteGenerado();
        reg.setSolicitadoPor(usuario);
        reg.setDepartamento(dep);
        reg.setTipoReporte(calc.tipoReporte.name());
        reg.setFormato(formato);
        reg.setParametrosFiltro(toJson(filtros));
        reg.setGeneradoConIa(conIa);
        reg.setPromptUsuario(promptUsuario);
        reg.setResumenIa(resumenIa);
        reg.setModeloIa(modeloIa);
        reg.setEstado("COMPLETADO");
        return reporteRepository.saveAndFlush(reg);
    }

    private String csvCell(String raw) {
        if (raw == null) {
            return "";
        }
        String val = raw;
        if (!val.isEmpty()) {
            char first = val.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r' || first == '\n') {
                val = "'" + val;
            }
        }
        boolean necesitaComillas = val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r");
        if (necesitaComillas) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private double redondear1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private CalculoReporte calculoVacio(LocalDate desde, LocalDate hasta, TipoReporte tipo) {
        return new CalculoReporte(
                desde, hasta, tipo, 0,
                new ReporteKpisResponse(0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0, Map.of()),
                List.of(), List.of(), List.of()
        );
    }

    private record CalculoReporte(
            LocalDate desde,
            LocalDate hasta,
            TipoReporte tipoReporte,
            int diasFestivosExcluidos,
            ReporteKpisResponse kpis,
            List<DepartamentoPuntualidadItem> porDepartamento,
            List<TendenciaSemanalItem> tendenciaSemanal,
            List<ReporteDetalleItem> detalleCompleto
    ) {}
}
