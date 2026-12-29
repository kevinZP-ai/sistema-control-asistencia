import { useMemo, useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart3,
  Download,
  FileSpreadsheet,
  FileText,
  History,
  Info,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { KpiCard } from '../components/KpiCard';
import { StatusBadge } from '../components/StatusBadge';
import { PaginationBar } from '../components/PaginationBar';
import { EmptyState } from '../components/EmptyState';
import { orgApi, reporteApi } from '../api/endpoints';
import { ApiClientError } from '../api/client';
import {
  formatShortDate,
  formatTimestampExact,
  useServerClock,
} from '../hooks/useServerClock';
import { useToast } from '../hooks/useToast';
import type {
  ResumenIaResponse,
  TendenciaSemanalItem,
  TipoReporte,
} from '../types/api';

type ReporteTab = 'analisis' | 'historial';

const PROMPT_CHIPS = [
  'Ausentismo último mes por departamento',
  'Top retardos esta quincena',
  'Resumen ejecutivo para gerencia',
];

const TIPO_REPORTE_LABELS: Record<TipoReporte, string> = {
  ASISTENCIA: 'Asistencia general',
  RETARDOS: 'Retardos',
  AUSENCIAS: 'Ausencias',
  NOVEDADES: 'Novedades y justificados',
};

function WeeklyTrendChart({ data }: { data: TendenciaSemanalItem[] }) {
  if (data.length === 0) {
    return (
      <div className="flex h-44 items-center justify-center text-xs text-slate-500">
        Sin suficientes semanas en el rango seleccionado.
      </div>
    );
  }

  const width = 440;
  const height = 160;
  const padX = 36;
  const padTop = 24;
  const padBottom = 30;
  const plotW = width - padX * 2;
  const plotH = height - padTop - padBottom;

  const maxVal = Math.max(10, ...data.map((d) => d.tasaAusentismo));
  const stepX = data.length > 1 ? plotW / (data.length - 1) : 0;

  const points = data.map((item, idx) => {
    const x = data.length === 1 ? width / 2 : padX + idx * stepX;
    const y = padTop + plotH - (item.tasaAusentismo / maxVal) * plotH;
    return { x, y, item };
  });

  const polyline = points.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');

  return (
    <svg
      viewBox={`0 0 ${width} ${height}`}
      role="img"
      aria-label="Gráfica de tendencia semanal de ausentismo"
      className="h-44 w-full"
    >
      {/* Líneas guía horizontales */}
      {[0, 0.5, 1].map((ratio) => {
        const y = padTop + plotH * (1 - ratio);
        return (
          <line
            key={ratio}
            x1={padX}
            y1={y}
            x2={width - padX}
            y2={y}
            stroke="#e2e8f0"
            strokeWidth="1"
            strokeDasharray={ratio === 0 ? undefined : '3 3'}
          />
        );
      })}

      {/* Línea principal */}
      {points.length > 1 && (
        <polyline
          fill="none"
          stroke="#1e3a8a"
          strokeWidth="2.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          points={polyline}
        />
      )}

      {/* Puntos y etiquetas */}
      {points.map((p, idx) => (
        <g key={`${p.item.etiqueta}-${idx}`}>
          <circle cx={p.x} cy={p.y} r="4.5" fill="#1e3a8a" stroke="#ffffff" strokeWidth="2" />
          <text
            x={p.x}
            y={Math.max(12, p.y - 10)}
            textAnchor="middle"
            fill="#1e3a8a"
            fontSize="10"
            fontWeight="700"
          >
            {p.item.tasaAusentismo.toFixed(1)}%
          </text>
          <text
            x={p.x}
            y={height - 8}
            textAnchor="middle"
            fill={idx === points.length - 1 ? '#0f172a' : '#64748b'}
            fontSize="10"
            fontWeight={idx === points.length - 1 ? '700' : '500'}
          >
            {p.item.etiqueta}
          </text>
        </g>
      ))}
    </svg>
  );
}

export function ReportesIaPage() {
  const clock = useServerClock(true);
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const defaultDesde = `${clock.isoDate.slice(0, 7)}-01`;
  const defaultHasta = clock.isoDate;

  const [activeTab, setActiveTab] = useState<ReporteTab>('analisis');

  // Filtros en formulario vs filtros aplicados
  const [draftDesde, setDraftDesde] = useState(defaultDesde);
  const [draftHasta, setDraftHasta] = useState(defaultHasta);
  const [draftDeptId, setDraftDeptId] = useState('');
  const [draftEmpId, setDraftEmpId] = useState('');
  const [draftTipo, setDraftTipo] = useState<TipoReporte>('ASISTENCIA');
  const [filterError, setFilterError] = useState<string | null>(null);

  const [applied, setApplied] = useState({
    desde: defaultDesde,
    hasta: defaultHasta,
    departamentoId: '',
    empleadoId: '',
    tipoReporte: 'ASISTENCIA' as TipoReporte,
  });
  const [detailPage, setDetailPage] = useState(0);
  const [histPage, setHistPage] = useState(0);

  // Asistente IA (guarda contexto aplicado para evitar etiquetas desincronizadas)
  const [prompt, setPrompt] = useState('');
  const [resumenIa, setResumenIa] = useState<{
    data: ResumenIaResponse;
    desde: string;
    hasta: string;
    deptName: string;
  } | null>(null);
  const [exporting, setExporting] = useState<'csv' | 'pdf' | null>(null);

  // --- Queries ---
  const { data: departamentos = [] } = useQuery({
    queryKey: ['departamentos'],
    queryFn: orgApi.listarDepartamentos,
  });

  const { data: empleadosPage } = useQuery({
    queryKey: ['empleados', 'catalogo-reportes'],
    queryFn: () => orgApi.listarEmpleados({ page: 0, size: 200 }),
  });

  const { data: analisis, isLoading: loadingAnalisis } = useQuery({
    queryKey: ['reportes', 'analisis', applied, detailPage],
    queryFn: () =>
      reporteApi.analizar({
        desde: applied.desde,
        hasta: applied.hasta,
        departamentoId: applied.departamentoId || undefined,
        empleadoId: applied.empleadoId || undefined,
        tipoReporte: applied.tipoReporte,
        page: detailPage,
        size: 20,
      }),
  });

  const { data: historialPage, isLoading: loadingHistorial } = useQuery({
    queryKey: ['reportes', 'historial', histPage],
    queryFn: () => reporteApi.historial({ page: histPage, size: 20 }),
    enabled: activeTab === 'historial',
  });

  const iaMutation = useMutation({
    mutationFn: (textoPrompt: string) =>
      reporteApi.generarResumenIa({
        desde: applied.desde,
        hasta: applied.hasta,
        departamentoId: applied.departamentoId ? Number(applied.departamentoId) : null,
        empleadoId: applied.empleadoId ? Number(applied.empleadoId) : null,
        tipoReporte: applied.tipoReporte,
        promptUsuario: textoPrompt.trim() || undefined,
      }),
    onSuccess: (res) => {
      setResumenIa({
        data: res,
        desde: applied.desde,
        hasta: applied.hasta,
        deptName: appliedDeptName,
      });
      queryClient.invalidateQueries({ queryKey: ['reportes', 'historial'] });
      if (!res.iaLlmDisponible) {
        showToast('info', 'Resumen generado con motor analítico local (Ollama no disponible en este equipo).');
      }
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo generar el resumen IA.');
    },
  });

  const handleApplyFilters = (e: FormEvent) => {
    e.preventDefault();
    setFilterError(null);
    if (!draftDesde || !draftHasta) {
      setFilterError('Indique fecha inicial y fecha final.');
      return;
    }
    if (draftHasta < draftDesde) {
      setFilterError('La fecha final debe ser igual o posterior a la fecha inicial.');
      return;
    }
    const diffDays =
      (new Date(`${draftHasta}T00:00:00`).getTime() - new Date(`${draftDesde}T00:00:00`).getTime()) /
        86_400_000 +
      1;
    if (diffDays > 366) {
      setFilterError('El rango máximo permitido por consulta es de 366 días.');
      return;
    }
    setResumenIa(null);
    setApplied({
      desde: draftDesde,
      hasta: draftHasta,
      departamentoId: draftDeptId,
      empleadoId: draftEmpId,
      tipoReporte: draftTipo,
    });
    setDetailPage(0);
  };

  const handleIaSubmit = (e: FormEvent) => {
    e.preventDefault();
    iaMutation.mutate(prompt);
  };

  const handleChipClick = (chip: string) => {
    setPrompt(chip);
    iaMutation.mutate(chip);
  };

  const handleExport = async (format: 'csv' | 'pdf') => {
    setExporting(format);
    try {
      const params = {
        desde: applied.desde,
        hasta: applied.hasta,
        departamentoId: applied.departamentoId || undefined,
        empleadoId: applied.empleadoId || undefined,
        tipoReporte: applied.tipoReporte,
      };
      if (format === 'csv') {
        await reporteApi.exportarCsv(params);
      } else {
        await reporteApi.exportarPdf(params);
      }
      showToast('success', `Archivo ${format.toUpperCase()} descargado correctamente.`);
      queryClient.invalidateQueries({ queryKey: ['reportes', 'historial'] });
    } catch (err) {
      showToast('error', err instanceof ApiClientError ? err.message : `No se pudo exportar el archivo ${format.toUpperCase()}.`);
    } finally {
      setExporting(null);
    }
  };

  const empleados = empleadosPage?.content ?? [];
  const kpis = analisis?.kpis;
  const detalle = analisis?.detalle;
  const histItems = historialPage?.content ?? [];
  const histPageNum = historialPage?.page?.number ?? historialPage?.number ?? 0;
  const histTotalPages = historialPage?.page?.totalPages ?? historialPage?.totalPages ?? 1;
  const histTotalElements = historialPage?.page?.totalElements ?? historialPage?.totalElements ?? histItems.length;
  const histPageSize = historialPage?.page?.size ?? historialPage?.size ?? 20;

  const appliedDeptName = useMemo(() => {
    if (!applied.departamentoId) return 'Todos los departamentos';
    return departamentos.find((d) => String(d.id) === applied.departamentoId)?.nombre ?? 'Departamento filtrado';
  }, [applied.departamentoId, departamentos]);

  return (
    <AppShell
      title="Reportes de Asistencia"
      actions={
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            disabled={exporting !== null}
            onClick={() => handleExport('csv')}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <FileSpreadsheet className="h-3.5 w-3.5 text-emerald-700" />
            {exporting === 'csv' ? 'Exportando...' : 'Exportar CSV'}
          </button>
          <button
            type="button"
            disabled={exporting !== null}
            onClick={() => handleExport('pdf')}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <FileText className="h-3.5 w-3.5 text-red-600" />
            {exporting === 'pdf' ? 'Exportando...' : 'Exportar PDF'}
          </button>
        </div>
      }
    >
      {/* Tabs Análisis actual / Historial */}
      <div className="mb-5 flex items-center gap-2 border-b border-slate-200 pb-3">
        <div role="tablist" aria-label="Vistas de reportes" className="flex items-center gap-1.5">
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'analisis'}
            onClick={() => setActiveTab('analisis')}
            className={`inline-flex items-center gap-2 rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
              activeTab === 'analisis'
                ? 'bg-blue-50 text-navy-800'
                : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
            }`}
          >
            <BarChart3 className="h-4 w-4" />
            Análisis actual
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'historial'}
            onClick={() => setActiveTab('historial')}
            className={`inline-flex items-center gap-2 rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
              activeTab === 'historial'
                ? 'bg-blue-50 text-navy-800'
                : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
            }`}
          >
            <History className="h-4 w-4" />
            Historial de reportes
          </button>
        </div>
      </div>

      {activeTab === 'analisis' && (
        <div className="space-y-5">
          {/* ASISTENTE DE REPORTES IA (fiel a Mockup 06) */}
          <section className="rounded-2xl border border-violet-200 bg-violet-50/40 p-5 shadow-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                  <Sparkles className="h-4 w-4" />
                </span>
                <h2 className="text-sm font-extrabold text-slate-900">Asistente de Reportes IA</h2>
              </div>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-violet-200 bg-white px-3 py-1 text-[11px] font-semibold text-violet-800">
                <ShieldCheck className="h-3.5 w-3.5 text-violet-600" />
                Solo lectura · Datos reales verificados
              </span>
            </div>

            <form onSubmit={handleIaSubmit} className="mt-4 flex flex-col gap-2.5 sm:flex-row">
              <input
                type="text"
                maxLength={500}
                value={prompt}
                onChange={(e) => setPrompt(e.target.value)}
                aria-label="Consulta al Asistente de Reportes IA"
                placeholder="Ej: Muéstrame los retardos del área de Operaciones este mes y resume los hallazgos clave..."
                className="flex-1 rounded-xl border border-violet-200 bg-white px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-violet-600 focus:outline-none"
              />
              <button
                type="submit"
                disabled={iaMutation.isPending}
                className="inline-flex shrink-0 items-center justify-center gap-2 rounded-xl bg-violet-700 px-5 py-2.5 text-xs font-bold text-white shadow-xs transition-colors hover:bg-violet-800 disabled:opacity-60"
              >
                <Sparkles className="h-4 w-4" />
                {iaMutation.isPending ? 'Analizando...' : 'Analizar con IA'}
              </button>
            </form>

            <div className="mt-3 flex flex-wrap items-center gap-2 text-xs">
              <span className="font-medium text-slate-500">Sugerencias:</span>
              {PROMPT_CHIPS.map((chip) => (
                <button
                  key={chip}
                  type="button"
                  disabled={iaMutation.isPending}
                  onClick={() => handleChipClick(chip)}
                  className="rounded-full border border-violet-200 bg-white px-3 py-1 text-[11px] font-semibold text-violet-800 transition-colors hover:bg-violet-100"
                >
                  {chip}
                </button>
              ))}
            </div>

            {resumenIa && (
              <div className="mt-4 rounded-xl border border-violet-200 bg-white p-4">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-2.5">
                  <span className="text-xs font-extrabold text-violet-800">Resumen Ejecutivo IA</span>
                  <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                    <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                      {formatShortDate(resumenIa.desde)} – {formatShortDate(resumenIa.hasta)}
                    </span>
                    <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                      {resumenIa.deptName}
                    </span>
                    <span
                      className={`inline-flex items-center gap-1 rounded-md px-2 py-0.5 font-bold ${
                        resumenIa.data.iaLlmDisponible
                          ? 'bg-emerald-50 text-emerald-700'
                          : 'bg-amber-50 text-amber-800'
                      }`}
                    >
                      <Info className="h-3 w-3" />
                      {resumenIa.data.modeloIa}
                    </span>
                  </div>
                </div>
                <div className="mt-3 whitespace-pre-line text-sm leading-relaxed text-slate-700">
                  {resumenIa.data.resumenIa}
                </div>
              </div>
            )}
          </section>

          {/* BARRA DE FILTROS */}
          <form
            onSubmit={handleApplyFilters}
            className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
          >
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-6">
              <div>
                <label htmlFor="rep-desde" className="block text-[11px] font-semibold text-slate-500">
                  Desde
                </label>
                <input
                  id="rep-desde"
                  type="date"
                  value={draftDesde}
                  onChange={(e) => setDraftDesde(e.target.value)}
                  className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs font-medium text-slate-800"
                />
              </div>
              <div>
                <label htmlFor="rep-hasta" className="block text-[11px] font-semibold text-slate-500">
                  Hasta
                </label>
                <input
                  id="rep-hasta"
                  type="date"
                  value={draftHasta}
                  onChange={(e) => setDraftHasta(e.target.value)}
                  className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs font-medium text-slate-800"
                />
              </div>
              <div>
                <label htmlFor="rep-dept" className="block text-[11px] font-semibold text-slate-500">
                  Departamento
                </label>
                <select
                  id="rep-dept"
                  value={draftDeptId}
                  onChange={(e) => setDraftDeptId(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-800"
                >
                  <option value="">Todos</option>
                  {departamentos.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.nombre}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="rep-emp" className="block text-[11px] font-semibold text-slate-500">
                  Empleado
                </label>
                <select
                  id="rep-emp"
                  value={draftEmpId}
                  onChange={(e) => setDraftEmpId(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-800"
                >
                  <option value="">Todos</option>
                  {empleados.map((e) => (
                    <option key={e.id} value={e.id}>
                      {e.nombres} {e.apellidos} ({e.codigoEmpleado})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="rep-tipo" className="block text-[11px] font-semibold text-slate-500">
                  Tipo de reporte
                </label>
                <select
                  id="rep-tipo"
                  value={draftTipo}
                  onChange={(e) => setDraftTipo(e.target.value as TipoReporte)}
                  className="mt-1 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-800"
                >
                  {(Object.keys(TIPO_REPORTE_LABELS) as TipoReporte[]).map((k) => (
                    <option key={k} value={k}>
                      {TIPO_REPORTE_LABELS[k]}
                    </option>
                  ))}
                </select>
              </div>
              <div className="flex items-end">
                <button
                  type="submit"
                  className="w-full rounded-xl bg-navy-900 px-4 py-2 text-xs font-bold text-white hover:bg-navy-800"
                >
                  Aplicar filtros
                </button>
              </div>
            </div>
            {filterError && (
              <p role="alert" className="mt-2.5 text-xs font-semibold text-red-600">
                {filterError}
              </p>
            )}
          </form>

          {/* 4 KPI CARDS */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <KpiCard
              label="% Puntualidad"
              value={kpis ? `${kpis.porcentajePuntualidad.toFixed(1)}%` : '—'}
              badgeText={kpis ? `${kpis.entradasATiempo} a tiempo` : undefined}
              tone="emerald"
            />
            <KpiCard
              label="Tasa de Ausentismo"
              value={kpis ? `${kpis.tasaAusentismo.toFixed(1)}%` : '—'}
              badgeText={
                kpis
                  ? `${kpis.totalAusencias} ${kpis.totalAusencias === 1 ? 'caso' : 'casos'}`
                  : undefined
              }
              tone="red"
            />
            <KpiCard
              label="Total Retardos"
              value={kpis ? kpis.totalRetardos : '—'}
              badgeText={kpis ? `${kpis.jornadasEsperadas} esperadas` : undefined}
              tone="amber"
            />
            <KpiCard
              label="Novedades Aprobadas"
              value={kpis ? kpis.totalNovedadesAprobadas : '—'}
              badgeText={
                analisis ? `${analisis.diasFestivosExcluidos} festivos excl.` : undefined
              }
              tone="sky"
            />
          </div>

          {/* 2 GRÁFICAS */}
          <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
            {/* Puntualidad vs Retardos por Departamento */}
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
              <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-bold text-slate-900">
                  Puntualidad vs Retardos por Departamento
                </h3>
                <div className="flex items-center gap-3 text-[11px] font-semibold text-slate-600">
                  <span className="inline-flex items-center gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-navy-800" />
                    Puntualidad
                  </span>
                  <span className="inline-flex items-center gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-amber-600" />
                    Retardos
                  </span>
                </div>
              </div>

              {loadingAnalisis ? (
                <div className="py-10 text-center text-xs text-slate-500">Calculando desglose...</div>
              ) : (analisis?.porDepartamento.length ?? 0) === 0 ? (
                <div className="py-10 text-center text-xs text-slate-500">
                  Sin marcaciones registradas en el período seleccionado.
                </div>
              ) : (
                <div className="space-y-4">
                  {analisis!.porDepartamento.map((dept) => (
                    <div key={dept.departamentoId}>
                      <div className="mb-1.5 flex items-center justify-between gap-2 text-xs">
                        <span className="font-semibold text-slate-800">{dept.departamentoNombre}</span>
                        <span className="tabular-nums font-bold text-slate-600">
                          {dept.porcentajePuntualidad.toFixed(1)}% / {dept.porcentajeRetardos.toFixed(1)}%
                        </span>
                      </div>
                      <div className="flex h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
                        <div
                          className="bg-navy-800 transition-all"
                          style={{ width: `${Math.min(100, Math.max(0, dept.porcentajePuntualidad))}%` }}
                        />
                        <div
                          className="bg-amber-600 transition-all"
                          style={{ width: `${Math.min(100, Math.max(0, dept.porcentajeRetardos))}%` }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Tendencia semanal de ausentismo */}
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
              <div className="mb-3 flex items-center justify-between gap-2">
                <h3 className="text-sm font-bold text-slate-900">Tendencia semanal de ausentismo</h3>
                <span className="text-[11px] font-medium text-slate-500">
                  {analisis?.tendenciaSemanal.length ?? 0} semana(s)
                </span>
              </div>
              {loadingAnalisis ? (
                <div className="py-10 text-center text-xs text-slate-500">Calculando tendencia...</div>
              ) : (
                <WeeklyTrendChart data={analisis?.tendenciaSemanal ?? []} />
              )}
            </section>
          </div>

          {/* TABLA DETALLE TRAZABLE */}
          <section className="rounded-2xl border border-slate-200 bg-white shadow-xs">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 px-5 py-4">
              <h3 className="text-sm font-bold text-slate-900">Detalle trazable de resultados</h3>
              <span className="tabular-nums text-xs text-slate-500">
                {formatShortDate(applied.desde)} – {formatShortDate(applied.hasta)} ·{' '}
                {detalle?.totalElements ?? 0} registro(s)
              </span>
            </div>

            {loadingAnalisis ? (
              <div className="p-8 text-center text-sm text-slate-500">Cargando registros detallados...</div>
            ) : (detalle?.content.length ?? 0) === 0 ? (
              <div className="p-6">
                <EmptyState
                  title="Sin registros en el rango"
                  description="Modifica las fechas o filtros para inspeccionar otras jornadas."
                />
              </div>
            ) : (
              <>
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm">
                    <thead>
                      <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                        <th className="px-4 py-3">Empleado</th>
                        <th className="px-4 py-3">Departamento</th>
                        <th className="px-4 py-3">Fecha / Turno</th>
                        <th className="px-4 py-3">Registro de Entrada</th>
                        <th className="px-4 py-3">Registro de Salida</th>
                        <th className="px-4 py-3">Retardo</th>
                        <th className="px-4 py-3">Estado</th>
                        <th className="px-4 py-3">Novedad</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {detalle!.content.map((row) => (
                        <tr key={row.asistenciaId} className="hover:bg-slate-50/70">
                          <td className="px-4 py-3">
                            <div className="font-semibold text-slate-900">{row.empleadoNombre}</div>
                            <div className="tabular-nums text-xs text-slate-500">{row.codigoEmpleado}</div>
                          </td>
                          <td className="px-4 py-3 text-xs font-medium text-slate-700">
                            {row.departamentoNombre}
                          </td>
                          <td className="px-4 py-3">
                            <div className="tabular-nums text-xs font-semibold text-slate-800">
                              {formatShortDate(row.fecha)}
                            </div>
                            <div className="text-[11px] text-slate-500">{row.turnoNombre}</div>
                          </td>
                          <td className="tabular-nums px-4 py-3 text-xs text-slate-800">
                            {row.fechaHoraEntrada ? (
                              formatTimestampExact(row.fechaHoraEntrada)
                            ) : (
                              <span className="font-medium text-red-600">Sin registro</span>
                            )}
                          </td>
                          <td className="tabular-nums px-4 py-3 text-xs text-slate-800">
                            {row.fechaHoraSalida ? (
                              formatTimestampExact(row.fechaHoraSalida)
                            ) : (
                              <span className="text-slate-400">Sin registro</span>
                            )}
                          </td>
                          <td className="tabular-nums px-4 py-3 text-xs font-semibold text-amber-700">
                            {row.minutosRetardo > 0 ? `${row.minutosRetardo} min` : '—'}
                          </td>
                          <td className="px-4 py-3">
                            <StatusBadge status={row.estado} />
                          </td>
                          <td className="px-4 py-3 text-xs text-slate-600">
                            {row.tipoNovedadNombre ?? '—'}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <PaginationBar
                  page={detalle!.page}
                  totalPages={detalle!.totalPages}
                  totalElements={detalle!.totalElements}
                  size={detalle!.size}
                  onPageChange={setDetailPage}
                />
              </>
            )}
          </section>
        </div>
      )}

      {/* TAB 2: HISTORIAL DE REPORTES */}
      {activeTab === 'historial' && (
        <section className="rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4">
            <h2 className="text-sm font-bold text-slate-900">
              Historial de reportes exportados y resúmenes IA
            </h2>
            <span className="inline-flex items-center gap-1 text-xs text-slate-500">
              <Download className="h-3.5 w-3.5" />
              Trazabilidad automática en PostgreSQL
            </span>
          </div>

          {loadingHistorial ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando historial...</div>
          ) : histItems.length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="Sin reportes en el historial"
                description="Cada exportación CSV/PDF o análisis con el Asistente IA quedará registrada aquí."
              />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                      <th className="px-4 py-3">Fecha y hora</th>
                      <th className="px-4 py-3">Solicitante</th>
                      <th className="px-4 py-3">Alcance / Tipo</th>
                      <th className="px-4 py-3">Formato / IA</th>
                      <th className="px-4 py-3">Prompt / Resumen</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {histItems.map((h) => (
                      <tr key={h.id} className="hover:bg-slate-50/70">
                        <td className="tabular-nums px-4 py-3 text-xs font-medium text-slate-800">
                          {formatTimestampExact(h.creadoEn)}
                        </td>
                        <td className="px-4 py-3 text-xs font-semibold text-slate-900">
                          {h.solicitadoPorEmail}
                        </td>
                        <td className="px-4 py-3 text-xs text-slate-700">
                          <div className="font-semibold">{h.tipoReporte}</div>
                          <div className="text-[11px] text-slate-500">{h.departamentoNombre}</div>
                        </td>
                        <td className="px-4 py-3 text-xs">
                          <span className="rounded-md bg-slate-100 px-2 py-0.5 font-bold text-slate-800">
                            {h.formato}
                          </span>
                          {h.generadoConIa && h.modeloIa && (
                            <div className="mt-1 text-[11px] font-semibold text-violet-700">
                              {h.modeloIa}
                            </div>
                          )}
                        </td>
                        <td className="max-w-md px-4 py-3 text-xs text-slate-600">
                          {h.promptUsuario && (
                            <div className="font-semibold text-slate-800">“{h.promptUsuario}”</div>
                          )}
                          {h.resumenIa && (
                            <div className="mt-1 line-clamp-2 text-[11px] text-slate-500">
                              {h.resumenIa}
                            </div>
                          )}
                          {!h.promptUsuario && !h.resumenIa && '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar
                page={histPageNum}
                totalPages={histTotalPages}
                totalElements={histTotalElements}
                size={histPageSize}
                onPageChange={setHistPage}
              />
            </>
          )}
        </section>
      )}
    </AppShell>
  );
}
