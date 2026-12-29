import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  Sparkles,
  CalendarClock,
  ClipboardCheck,
  Eye,
  SlidersHorizontal,
  X,
  CheckCircle,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { KpiCard } from '../components/KpiCard';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';
import { SlideOver } from '../components/SlideOver';
import { EmptyState } from '../components/EmptyState';
import { useAuth } from '../auth/AuthContext';
import { asistenciaApi, orgApi, reporteApi } from '../api/endpoints';
import { ApiClientError } from '../api/client';
import { formatShortDate, formatTimestampExact, useServerClock } from '../hooks/useServerClock';
import { useToast } from '../hooks/useToast';
import type { EstadoAsistencia, PanelDiarioRegistroItem, TipoMarcacion } from '../types/api';

const STATUS_PILLS: Array<{ value: EstadoAsistencia | ''; label: string }> = [
  { value: '', label: 'Todos' },
  { value: 'PRESENTE', label: 'Presente' },
  { value: 'RETARDO', label: 'Retardo' },
  { value: 'AUSENTE', label: 'Ausente' },
  { value: 'JUSTIFICADO', label: 'Justificado' },
  { value: 'INCOMPLETO', label: 'Incompleto' },
  { value: 'SALIDA_ANTICIPADA', label: 'Salida anticipada' },
];

export function PanelDiarioPage() {
  const { usuario } = useAuth();
  const clock = useServerClock(true);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const isRrhh = usuario?.rol === 'ADMIN_RRHH';
  const canCloseDay = usuario?.rol === 'ADMIN_RRHH' || usuario?.rol === 'ADMIN_SISTEMA';

  const [fecha, setFecha] = useState(() => clock.isoDate);
  const [departamentoId, setDepartamentoId] = useState<string>('');
  const [estadoFiltro, setEstadoFiltro] = useState<EstadoAsistencia | ''>('');
  const [busqueda, setBusqueda] = useState('');

  // Resumen IA rápido del día (con fecha capturada para evitar desincronización)
  const [resumenDia, setResumenDia] = useState<{ texto: string; modelo: string; fecha: string } | null>(null);

  // Modal ajuste auditado (RF-13)
  const [ajusteOpen, setAjusteOpen] = useState(false);
  const [ajusteEmpId, setAjusteEmpId] = useState<string>('');
  const [ajusteTipo, setAjusteTipo] = useState<TipoMarcacion>('ENTRADA');
  const [ajusteHora, setAjusteHora] = useState('08:00:00');
  const [ajusteMotivo, setAjusteMotivo] = useState('');
  const [ajusteError, setAjusteError] = useState<string | null>(null);

  // Drawer bitácora de marcaciones de una fila
  const [selectedRow, setSelectedRow] = useState<PanelDiarioRegistroItem | null>(null);

  const { data: departamentos = [] } = useQuery({
    queryKey: ['departamentos'],
    queryFn: orgApi.listarDepartamentos,
  });

  const { data: empleadosActivosModal } = useQuery({
    queryKey: ['empleados', 'activos-panel-ajuste'],
    queryFn: () => orgApi.listarEmpleados({ estado: 'ACTIVO', page: 0, size: 200 }),
    enabled: isRrhh && ajusteOpen,
  });

  const { data: panel, isLoading } = useQuery({
    queryKey: ['asistencia', 'panel-diario', fecha, departamentoId, estadoFiltro, busqueda],
    queryFn: () =>
      asistenciaApi.panelDiario({
        fecha,
        departamentoId: departamentoId || undefined,
        estado: estadoFiltro,
        q: busqueda.trim() || undefined,
      }),
  });

  const { data: marcacionesRow = [], isLoading: loadingMarcaciones } = useQuery({
    queryKey: ['asistencia', 'marcaciones', selectedRow?.asistenciaId],
    queryFn: () => asistenciaApi.marcacionesDeJornada(selectedRow!.asistenciaId!),
    enabled: Boolean(selectedRow?.asistenciaId),
  });

  const iaMutation = useMutation({
    mutationFn: () =>
      reporteApi.generarResumenIa({
        desde: fecha,
        hasta: fecha,
        departamentoId: departamentoId ? Number(departamentoId) : null,
        promptUsuario: `Resume la puntualidad, retardos y ausencias de la jornada del ${fecha}.`,
      }),
    onSuccess: (res) => {
      setResumenDia({ texto: res.resumenIa, modelo: res.modeloIa, fecha });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo consultar el resumen IA.');
    },
  });

  const cierreMutation = useMutation({
    mutationFn: () => asistenciaApi.ejecutarCierreDiario(fecha),
    onSuccess: (res) => {
      if (res.esFestivo) {
        showToast('info', `${formatShortDate(res.fecha)} es festivo (${res.nombreFestivo}): no se generaron ausencias.`);
      } else {
        showToast(
          'success',
          `Cierre ejecutado: ${res.ausentesGenerados} ausente(s), ${res.incompletosMarcados} incompleto(s), ${res.justificadosGenerados} justificado(s).`
        );
      }
      queryClient.invalidateQueries({ queryKey: ['asistencia', 'panel-diario'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'Error al ejecutar cierre diario.');
    },
  });

  const ajusteMutation = useMutation({
    mutationFn: () => {
      const normalizedHora = ajusteHora.length === 5 ? `${ajusteHora}:00` : ajusteHora;
      return asistenciaApi.registrarAjuste({
        empleadoId: Number(ajusteEmpId),
        fecha,
        tipo: ajusteTipo,
        fechaHoraRegistro: `${fecha}T${normalizedHora}-05:00`,
        motivoAjuste: ajusteMotivo.trim(),
      });
    },
    onSuccess: () => {
      showToast('success', 'Ajuste auditado registrado y jornada recalculada.');
      setAjusteOpen(false);
      setAjusteMotivo('');
      setAjusteError(null);
      queryClient.invalidateQueries({ queryKey: ['asistencia'] });
    },
    onError: (err) => {
      setAjusteError(err instanceof ApiClientError ? err.message : 'No se pudo registrar el ajuste.');
    },
  });

  const abrirAjustePara = (empId?: number) => {
    const defaultId = empId ? String(empId) : panel?.registros[0]?.empleadoId ? String(panel.registros[0].empleadoId) : '';
    setAjusteEmpId(defaultId);
    setAjusteTipo('ENTRADA');
    setAjusteHora('08:00:00');
    setAjusteMotivo('');
    setAjusteError(null);
    setAjusteOpen(true);
  };

  const handleAjusteSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!ajusteEmpId) {
      setAjusteError('Selecciona un empleado.');
      return;
    }
    if (ajusteMotivo.trim().length < 10) {
      setAjusteError('El motivo del ajuste debe tener al menos 10 caracteres.');
      return;
    }
    setAjusteError(null);
    ajusteMutation.mutate();
  };

  const plantilla = panel?.plantillaActiva ?? 0;
  const pct = (n: number) => (plantilla > 0 ? `${((n * 100) / plantilla).toFixed(1)}%` : '0.0%');

  return (
    <AppShell
      title="Control Diario de Asistencia"
      actions={
        <div className="flex flex-wrap items-center gap-2">
          <input
            type="date"
            aria-label="Fecha del panel diario"
            value={fecha}
            onChange={(e) => setFecha(e.target.value)}
            className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700"
          />
          <select
            aria-label="Filtrar por departamento"
            value={departamentoId}
            onChange={(e) => setDepartamentoId(e.target.value)}
            className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700"
          >
            <option value="">Todos los departamentos</option>
            {departamentos.map((d) => (
              <option key={d.id} value={d.id}>
                {d.nombre}
              </option>
            ))}
          </select>
        </div>
      }
    >
      <div className="space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
          <span>
            Plantilla activa evaluada ({formatShortDate(fecha)}):{' '}
            <strong className="tabular-nums text-slate-900">{plantilla} empleados</strong>
            {panel?.esFestivo && (
              <span className="ml-2 rounded-full bg-sky-50 px-2.5 py-0.5 font-semibold text-sky-700">
                Festivo: {panel.nombreFestivo}
              </span>
            )}
          </span>
          {canCloseDay && (
            <button
              type="button"
              disabled={cierreMutation.isPending}
              onClick={() => cierreMutation.mutate()}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              <CheckCircle className="h-3.5 w-3.5 text-navy-700" />
              {cierreMutation.isPending ? 'Ejecutando cierre…' : 'Ejecutar cierre diario'}
            </button>
          )}
        </div>

        {/* 5 KPI Cards (Mockup 02) */}
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <KpiCard
            label="Presentes a tiempo"
            value={panel?.presentes ?? 0}
            badgeText={pct(panel?.presentes ?? 0)}
            tone="emerald"
          />
          <KpiCard
            label="Con retardo"
            value={panel?.retardos ?? 0}
            badgeText={pct(panel?.retardos ?? 0)}
            tone="amber"
          />
          <KpiCard
            label="Ausentes sin justificar"
            value={panel?.ausentes ?? 0}
            badgeText={pct(panel?.ausentes ?? 0)}
            tone="red"
          />
          <KpiCard
            label="Con novedad aprobada"
            value={panel?.justificados ?? 0}
            badgeText={pct(panel?.justificados ?? 0)}
            tone="sky"
          />
          <KpiCard
            label="Puntualidad del día"
            value={`${(panel?.puntualidadPorcentaje ?? 0).toFixed(1)}%`}
            badgeText={panel?.incompletos ? `${panel.incompletos} incompl.` : '0 tolerancia'}
            tone="navy"
          />
        </div>

        {/* Banner novedades pendientes + botón Resumen IA */}
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-5 py-3.5 shadow-xs">
          <div className="flex items-center gap-3">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-50 text-navy-700">
              <ClipboardCheck className="h-4 w-4" />
            </span>
            <div>
              <div className="text-sm font-bold text-slate-900">
                {panel?.novedadesPendientes ?? 0} solicitud(es) de novedad pendiente(s) de revisión
              </div>
              <div className="text-xs text-slate-500">
                Incapacidades médicas, permisos remunerados y solicitudes de regularización.
              </div>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => navigate('/novedades')}
              className="rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Revisar bandeja
            </button>
            <button
              type="button"
              disabled={iaMutation.isPending}
              onClick={() => iaMutation.mutate()}
              className="inline-flex items-center gap-1.5 rounded-xl border border-violet-200 bg-violet-50 px-3.5 py-2 text-xs font-bold text-violet-700 hover:bg-violet-100 disabled:opacity-60"
            >
              <Sparkles className="h-3.5 w-3.5" />
              {iaMutation.isPending ? 'Analizando…' : 'Consultar resumen del día con IA'}
            </button>
          </div>
        </div>

        {/* Resumen inteligente colapsable */}
        {resumenDia && (
          <div className="relative rounded-xl border border-violet-200 bg-violet-50/60 px-5 py-4">
            <button
              type="button"
              onClick={() => setResumenDia(null)}
              aria-label="Cerrar resumen IA"
              className="absolute top-3 right-3 rounded-lg p-1 text-violet-500 hover:bg-violet-100"
            >
              <X className="h-4 w-4" />
            </button>
            <div className="flex items-center gap-2 text-xs font-bold text-violet-800">
              <Sparkles className="h-4 w-4" />
              <span>Resumen inteligente de la jornada — {formatShortDate(resumenDia.fecha)}</span>
              <span className="rounded-full bg-white px-2 py-0.5 text-[10px] font-semibold text-violet-700">
                {resumenDia.modelo}
              </span>
            </div>
            <p className="mt-2 whitespace-pre-line text-xs leading-relaxed text-slate-700">
              {resumenDia.texto}
            </p>
          </div>
        )}

        {/* Tabla principal Asistencia del día */}
        <section className="rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 p-5">
            <div>
              <h2 className="text-base font-bold text-slate-900">Asistencia del día</h2>
              <p className="mt-0.5 text-xs text-slate-500">
                Registro auditado de entradas, salidas y novedades de la jornada.
              </p>
            </div>
            <div className="flex flex-wrap items-center gap-2.5">
              <div className="relative">
                <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  type="search"
                  placeholder="Buscar por nombre o código…"
                  value={busqueda}
                  onChange={(e) => setBusqueda(e.target.value)}
                  className="w-56 rounded-xl border border-slate-200 bg-slate-50 py-2 pr-3 pl-9 text-xs text-slate-900 placeholder:text-slate-400 focus:border-navy-700 focus:bg-white focus:outline-none"
                />
              </div>
              {isRrhh && (
                <button
                  type="button"
                  onClick={() => abrirAjustePara()}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-navy-800 px-4 py-2 text-xs font-bold text-white hover:bg-navy-900"
                >
                  <CalendarClock className="h-4 w-4" />
                  Registrar ajuste auditado
                </button>
              )}
            </div>
          </div>

          {/* Pastillas de filtro por estado */}
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 px-5 py-3">
            <div className="flex flex-wrap items-center gap-1.5">
              {STATUS_PILLS.map((pill) => (
                <button
                  key={pill.label}
                  type="button"
                  onClick={() => setEstadoFiltro(pill.value)}
                  className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                    estadoFiltro === pill.value
                      ? 'bg-navy-800 text-white'
                      : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  {pill.label}
                </button>
              ))}
            </div>
            <span className="tabular-nums text-xs text-slate-500">
              Mostrando {panel?.registros.length ?? 0} de {plantilla} registros
            </span>
          </div>

          <div className="overflow-x-auto">
            {isLoading ? (
              <div className="p-8 text-center text-sm text-slate-500">Cargando panel diario…</div>
            ) : !panel || panel.registros.length === 0 ? (
              <div className="p-6">
                <EmptyState
                  title="Sin registros para los filtros seleccionados"
                  description="Prueba limpiando el filtro de estado, departamento o búsqueda."
                />
              </div>
            ) : (
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-200 bg-slate-50/70 text-[11px] font-semibold text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Empleado</th>
                    <th className="px-4 py-3">Departamento</th>
                    <th className="px-4 py-3">Turno</th>
                    <th className="px-4 py-3">Registro de Entrada</th>
                    <th className="px-4 py-3">Registro de Salida</th>
                    <th className="px-4 py-3">Retardo</th>
                    <th className="px-4 py-3">Estado</th>
                    <th className="px-4 py-3 text-right">Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {panel.registros.map((r) => (
                    <tr key={r.empleadoId} className="hover:bg-slate-50/80">
                      <td className="px-4 py-3">
                        <div className="font-bold text-slate-900">{r.nombreCompleto}</div>
                        <div className="text-[11px] text-slate-500">
                          {r.codigoEmpleado} · {r.cargo}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-slate-700">{r.departamentoNombre}</td>
                      <td className="tabular-nums px-4 py-3 text-slate-600">
                        {r.horaEntradaTurno && r.horaSalidaTurno
                          ? `${r.horaEntradaTurno.slice(0, 5)} – ${r.horaSalidaTurno.slice(0, 5)}`
                          : r.turnoNombre}
                      </td>
                      <td className="tabular-nums px-4 py-3 font-medium text-slate-800">
                        {r.fechaHoraEntrada ? (
                          formatTimestampExact(r.fechaHoraEntrada)
                        ) : (
                          <span className="text-red-600">Sin registro</span>
                        )}
                      </td>
                      <td className="tabular-nums px-4 py-3 text-slate-600">
                        {r.fechaHoraSalida ? formatTimestampExact(r.fechaHoraSalida) : 'Pendiente'}
                      </td>
                      <td className="tabular-nums px-4 py-3 font-bold text-amber-700">
                        {r.minutosRetardo > 0 ? `+${r.minutosRetardo}m` : '—'}
                      </td>
                      <td className="px-4 py-3">
                        <StatusBadge status={r.estado ?? 'SIN_REGISTRO'} />
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          {r.asistenciaId && (
                            <button
                              type="button"
                              onClick={() => setSelectedRow(r)}
                              title="Ver bitácora de marcaciones"
                              aria-label={`Ver bitácora de ${r.nombreCompleto}`}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-navy-800"
                            >
                              <Eye className="h-4 w-4" />
                            </button>
                          )}
                          {isRrhh && (
                            <button
                              type="button"
                              onClick={() => abrirAjustePara(r.empleadoId)}
                              title="Registrar ajuste auditado"
                              aria-label={`Ajustar marcación de ${r.nombreCompleto}`}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-navy-800"
                            >
                              <SlidersHorizontal className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      </div>

      {/* Modal: Registrar ajuste auditado (RF-13) */}
      <Modal
        open={ajusteOpen}
        title="Registrar ajuste auditado de marcación"
        subtitle={`Jornada ${formatShortDate(fecha)} · Se conserva el registro original en la bitácora inmutable`}
        onClose={() => setAjusteOpen(false)}
      >
        <form onSubmit={handleAjusteSubmit} className="space-y-4">
          {ajusteError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {ajusteError}
            </div>
          )}

          <div>
            <label htmlFor="ajuste-emp" className="block text-xs font-semibold text-slate-700">
              Empleado
            </label>
            <select
              id="ajuste-emp"
              value={ajusteEmpId}
              onChange={(e) => setAjusteEmpId(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm text-slate-900"
            >
              {empleadosActivosModal?.content?.length
                ? empleadosActivosModal.content.map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.codigoEmpleado} — {emp.nombres} {emp.apellidos}
                    </option>
                  ))
                : (panel?.registros ?? []).map((r) => (
                    <option key={r.empleadoId} value={r.empleadoId}>
                      {r.codigoEmpleado} — {r.nombreCompleto}
                    </option>
                  ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="ajuste-tipo" className="block text-xs font-semibold text-slate-700">
                Tipo de marcación
              </label>
              <select
                id="ajuste-tipo"
                value={ajusteTipo}
                onChange={(e) => setAjusteTipo(e.target.value as TipoMarcacion)}
                className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm text-slate-900"
              >
                <option value="ENTRADA">ENTRADA</option>
                <option value="SALIDA">SALIDA</option>
              </select>
            </div>
            <div>
              <label htmlFor="ajuste-hora" className="block text-xs font-semibold text-slate-700">
                Hora exacta (HH:mm:ss)
              </label>
              <input
                id="ajuste-hora"
                type="time"
                step={1}
                value={ajusteHora}
                onChange={(e) => setAjusteHora(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
            </div>
          </div>

          <div>
            <label htmlFor="ajuste-motivo" className="block text-xs font-semibold text-slate-700">
              Motivo del ajuste (mínimo 10 caracteres)
            </label>
            <textarea
              id="ajuste-motivo"
              rows={3}
              placeholder="Ej: Falla verificada de red corporativa al inicio de jornada…"
              value={ajusteMotivo}
              onChange={(e) => setAjusteMotivo(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm text-slate-900"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setAjusteOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={ajusteMutation.isPending}
              className="rounded-xl bg-navy-800 px-4 py-2 text-xs font-bold text-white hover:bg-navy-900 disabled:opacity-60"
            >
              {ajusteMutation.isPending ? 'Guardando…' : 'Guardar ajuste'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Drawer: Bitácora inmutable de marcaciones */}
      <SlideOver
        open={Boolean(selectedRow)}
        title={`Bitácora de marcaciones — ${selectedRow?.nombreCompleto ?? ''}`}
        subtitle={`Jornada ${formatShortDate(fecha)}`}
        onClose={() => setSelectedRow(null)}
      >
        {loadingMarcaciones ? (
          <p className="text-xs text-slate-500">Cargando bitácora…</p>
        ) : marcacionesRow.length === 0 ? (
          <p className="text-xs text-slate-500">No hay eventos individuales registrados en esta jornada.</p>
        ) : (
          <ol className="space-y-3">
            {marcacionesRow.map((m) => (
              <li key={m.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 text-xs">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-bold text-slate-900">{m.tipo}</span>
                  <span
                    className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                      m.esAjuste ? 'bg-amber-100 text-amber-800' : 'bg-blue-100 text-navy-800'
                    }`}
                  >
                    {m.esAjuste ? 'Ajuste auditado' : m.origen}
                  </span>
                </div>
                <div className="tabular-nums mt-1 font-semibold text-navy-900">
                  {formatTimestampExact(m.fechaHoraRegistro)}
                </div>
                <div className="mt-1 text-[11px] text-slate-500">
                  Registrado por: {m.registradoPorEmail} {m.ipOrigen ? `· IP ${m.ipOrigen}` : ''}
                </div>
                {m.motivoAjuste && (
                  <p className="mt-1.5 rounded-lg bg-white p-2 text-[11px] text-slate-700">
                    <strong>Motivo:</strong> {m.motivoAjuste}
                  </p>
                )}
              </li>
            ))}
          </ol>
        )}
      </SlideOver>
    </AppShell>
  );
}
