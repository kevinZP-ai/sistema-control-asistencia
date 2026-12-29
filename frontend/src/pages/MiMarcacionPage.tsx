import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
  Clock,
  LogIn,
  LogOut,
  CheckCircle2,
  Circle,
  FilePlus2,
  Info,
  Calendar,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { StatusBadge } from '../components/StatusBadge';
import { EmptyState } from '../components/EmptyState';
import { PaginationBar } from '../components/PaginationBar';
import { asistenciaApi } from '../api/endpoints';
import { ApiClientError } from '../api/client';
import {
  formatMinutesDuration,
  formatShortDate,
  formatTimestampExact,
  useServerClock,
} from '../hooks/useServerClock';
import { useToast } from '../hooks/useToast';
import type { TipoMarcacion } from '../types/api';

const MESES = [
  'enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
  'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre',
];

export function MiMarcacionPage() {
  const clock = useServerClock(true);
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const { data: resumen, isLoading, error } = useQuery({
    queryKey: ['asistencia', 'mi-resumen'],
    queryFn: asistenciaApi.miResumen,
  });

  const marcacionMutation = useMutation({
    mutationFn: (tipo: TipoMarcacion) => asistenciaApi.registrarMarcacion(tipo, 'WEB'),
    onSuccess: (res) => {
      const hora = formatTimestampExact(res.fechaHoraRegistro);
      showToast(
        'success',
        `${res.tipo === 'ENTRADA' ? 'Entrada' : 'Salida'} registrada: ${hora} (${res.estadoJornada}).`
      );
      queryClient.invalidateQueries({ queryKey: ['asistencia'] });
    },
    onError: (err) => {
      const msg = err instanceof ApiClientError ? err.message : 'No se pudo registrar la marcación.';
      showToast('error', msg);
    },
  });

  const entradaRegistrada = Boolean(resumen?.jornadaHoy?.fechaHoraEntrada);
  const salidaRegistrada = Boolean(resumen?.jornadaHoy?.fechaHoraSalida);
  const canClockIn = !entradaRegistrada && !marcacionMutation.isPending && Boolean(resumen?.turnoVigente);
  const canClockOut = entradaRegistrada && !salidaRegistrada && !marcacionMutation.isPending;

  return (
    <AppShell title="Mi Marcación">
      {isLoading ? (
        <div className="space-y-4">
          <div className="h-56 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          <div className="grid gap-4 lg:grid-cols-2">
            <div className="h-52 animate-pulse rounded-2xl border border-slate-200 bg-white" />
            <div className="h-52 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          </div>
        </div>
      ) : error ? (
        <EmptyState
          title="No tienes perfil de empleado asociado"
          description={
            error instanceof ApiClientError
              ? error.message
              : 'Esta vista requiere un perfil de empleado activo vinculado a tu usuario.'
          }
        />
      ) : resumen ? (
        <div className="space-y-6">
          {/* Aviso no laborable / festivo (marcación extraordinaria permitida) */}
          {(resumen.hoyEsFestivo || !resumen.hoyEsLaborable) && (
            <div className="flex items-start gap-2.5 rounded-xl border border-sky-200 bg-sky-50 px-4 py-3 text-xs text-sky-900">
              <Info className="mt-0.5 h-4 w-4 shrink-0 text-sky-600" />
              <span>
                {resumen.hoyEsFestivo
                  ? `Hoy es día festivo (${resumen.nombreFestivoHoy}). El cierre automático no generará ausencias; puedes marcar normalmente si realizas jornada extraordinaria.`
                  : 'Hoy figura como día no laborable en tu turno vigente. El cierre automático no generará ausencias; si laboras hoy puedes registrar tu asistencia normalmente.'}
              </span>
            </div>
          )}

          {/* Tarjeta principal de reloj oficial y botones Entrada / Salida (Mockup 03) */}
          <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex flex-wrap items-center gap-2.5">
                  <span className="text-sm font-semibold text-slate-700">
                    {clock.formattedDateLong}
                  </span>
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                    <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" aria-hidden="true" />
                    Fecha y hora oficial del servidor
                  </span>
                </div>
                <div className="tabular-nums mt-2 text-4xl font-extrabold tracking-tight text-navy-900 sm:text-5xl">
                  {clock.formattedTime}
                </div>
              </div>

              <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-slate-50 px-4 py-3">
                <Clock className="h-5 w-5 text-navy-700" />
                <div>
                  <div className="text-[11px] font-medium text-slate-500">Turno vigente (0 tolerancia)</div>
                  <div className="tabular-nums text-sm font-bold text-slate-900">
                    {resumen.turnoVigente
                      ? `${resumen.turnoVigente.nombre} · ${resumen.turnoVigente.horaEntrada.slice(0, 5)} – ${resumen.turnoVigente.horaSalida.slice(0, 5)}`
                      : 'Sin turno asignado'}
                  </div>
                </div>
              </div>
            </div>

            {/* Botones de marcación */}
            <div className="mt-6 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                disabled={!canClockIn}
                onClick={() => marcacionMutation.mutate('ENTRADA')}
                className="flex items-center justify-center gap-2.5 rounded-xl bg-navy-700 px-6 py-4 text-base font-bold text-white shadow-xs transition-colors hover:bg-navy-800 disabled:cursor-not-allowed disabled:bg-slate-200 disabled:text-slate-500"
              >
                <LogIn className="h-5 w-5" />
                {entradaRegistrada ? 'Entrada registrada' : 'Registrar Entrada'}
              </button>

              <button
                type="button"
                disabled={!canClockOut}
                onClick={() => marcacionMutation.mutate('SALIDA')}
                className={`flex items-center justify-center gap-2.5 rounded-xl border px-6 py-4 text-base font-bold transition-colors ${
                  canClockOut
                    ? 'border-navy-700 bg-white text-navy-800 hover:bg-blue-50'
                    : 'cursor-not-allowed border-slate-200 bg-slate-100 text-slate-400'
                }`}
              >
                <LogOut className="h-5 w-5" />
                {salidaRegistrada ? 'Salida registrada' : 'Registrar Salida'}
              </button>
            </div>

            {/* Indicador de 2 pasos */}
            <div className="mt-4 grid gap-3 rounded-xl border border-slate-200 bg-slate-50/70 p-4 sm:grid-cols-2">
              <div className="flex items-center gap-3">
                {entradaRegistrada ? (
                  <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
                ) : (
                  <Circle className="h-5 w-5 shrink-0 text-slate-400" />
                )}
                <div className="min-w-0">
                  <div className="text-[11px] font-medium text-slate-500">Paso 1</div>
                  <div className="tabular-nums truncate text-xs font-semibold text-slate-900">
                    {entradaRegistrada
                      ? `Entrada: ${formatTimestampExact(resumen.jornadaHoy?.fechaHoraEntrada)} (${resumen.jornadaHoy?.estado})`
                      : 'Entrada: Pendiente de registro'}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-3">
                {salidaRegistrada ? (
                  <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
                ) : (
                  <Circle className="h-5 w-5 shrink-0 text-slate-400" />
                )}
                <div className="min-w-0">
                  <div className="text-[11px] font-medium text-slate-500">Paso 2</div>
                  <div className="tabular-nums truncate text-xs font-semibold text-slate-900">
                    {salidaRegistrada
                      ? `Salida: ${formatTimestampExact(resumen.jornadaHoy?.fechaHoraSalida)} · ${formatMinutesDuration(resumen.jornadaHoy?.minutosTrabajados ?? 0)}`
                      : 'Salida: Pendiente de registro'}
                  </div>
                </div>
              </div>
            </div>
          </section>

          {/* Fila inferior: Resumen del mes + Últimas jornadas */}
          <div className="grid gap-6 lg:grid-cols-[0.95fr_1.35fr]">
            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <h2 className="text-base font-bold text-slate-900">Resumen de mi mes</h2>
              <p className="mt-0.5 text-xs text-slate-500">
                Acumulado de {MESES[(resumen.resumenMes.mes - 1) % 12]} {resumen.resumenMes.anio}
              </p>

              <div className="mt-5 grid grid-cols-2 gap-3">
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                  <div className="text-xs font-medium text-slate-600">Días asistidos</div>
                  <div className="tabular-nums mt-2 text-2xl font-extrabold text-emerald-700">
                    {resumen.resumenMes.diasAsistidos}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                  <div className="text-xs font-medium text-slate-600">Retardos</div>
                  <div className="tabular-nums mt-2 text-2xl font-extrabold text-amber-700">
                    {resumen.resumenMes.retardos}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                  <div className="text-xs font-medium text-slate-600">Ausencias</div>
                  <div className="tabular-nums mt-2 text-2xl font-extrabold text-slate-900">
                    {resumen.resumenMes.ausencias}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                  <div className="text-xs font-medium text-slate-600">Novedades aprobadas</div>
                  <div className="tabular-nums mt-2 text-2xl font-extrabold text-sky-700">
                    {resumen.resumenMes.novedadesAprobadas}
                  </div>
                </div>
              </div>
            </section>

            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-base font-bold text-slate-900">Mis últimas jornadas</h2>
                  <p className="mt-0.5 text-xs text-slate-500">Últimos 5 días laborales registrados</p>
                </div>
                <button
                  type="button"
                  onClick={() => navigate('/novedades?nueva=1')}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  <FilePlus2 className="h-3.5 w-3.5 text-navy-700" />
                  Solicitar novedad / reportar olvido
                </button>
              </div>

              <div className="mt-4 overflow-x-auto">
                {resumen.ultimasJornadas.length === 0 ? (
                  <EmptyState
                    title="Sin jornadas previas registradas"
                    description="Tus asistencias diarias aparecerán aquí con fecha y hora exacta oficial."
                  />
                ) : (
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-slate-200 text-[11px] font-semibold text-slate-500">
                        <th className="py-2.5 pr-3">Entrada</th>
                        <th className="py-2.5 pr-3">Salida</th>
                        <th className="py-2.5 pr-3">Retardo</th>
                        <th className="py-2.5 text-right">Estado</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {resumen.ultimasJornadas.map((j) => (
                        <tr key={j.id} className="hover:bg-slate-50/80">
                          <td className="tabular-nums py-3 pr-3 font-medium text-slate-800">
                            {j.fechaHoraEntrada ? formatTimestampExact(j.fechaHoraEntrada) : `${formatShortDate(j.fecha)} —`}
                          </td>
                          <td className="tabular-nums py-3 pr-3 text-slate-600">
                            {j.fechaHoraSalida ? formatTimestampExact(j.fechaHoraSalida) : `${formatShortDate(j.fecha)} —`}
                          </td>
                          <td className="tabular-nums py-3 pr-3 font-semibold text-amber-700">
                            {j.minutosRetardo > 0 ? `+${j.minutosRetardo}m` : '—'}
                          </td>
                          <td className="py-3 text-right">
                            <StatusBadge status={j.estado} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </section>
          </div>
        </div>
      ) : null}
    </AppShell>
  );
}

export function MiHistorialPage() {
  const clock = useServerClock(true);
  const [desde, setDesde] = useState(() => {
    const d = new Date();
    d.setDate(1);
    return d.toISOString().slice(0, 10);
  });
  const [hasta, setHasta] = useState(() => clock.isoDate);
  const [page, setPage] = useState(0);

  const { data, isLoading } = useQuery({
    queryKey: ['asistencia', 'mi-historial', desde, hasta, page],
    queryFn: () => asistenciaApi.miHistorial({ desde, hasta, page, size: 15 }),
  });

  const rows = data?.content ?? [];
  const totalElements = data?.page?.totalElements ?? data?.totalElements ?? rows.length;
  const totalPages = data?.page?.totalPages ?? data?.totalPages ?? 1;

  return (
    <AppShell title="Mi Historial de Asistencia">
      <div className="rounded-2xl border border-slate-200 bg-white shadow-xs">
        <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 p-5">
          <div>
            <h2 className="text-base font-bold text-slate-900">Registro personal de jornadas</h2>
            <p className="mt-0.5 text-xs text-slate-500">
              Consulta tus entradas, salidas exactas, retardos y novedades vinculadas.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <label className="text-xs font-medium text-slate-600">
              Desde
              <input
                type="date"
                value={desde}
                onChange={(e) => {
                  setDesde(e.target.value);
                  setPage(0);
                }}
                className="mt-1 block rounded-xl border border-slate-300 px-3 py-1.5 text-xs text-slate-900"
              />
            </label>
            <label className="text-xs font-medium text-slate-600">
              Hasta
              <input
                type="date"
                value={hasta}
                onChange={(e) => {
                  setHasta(e.target.value);
                  setPage(0);
                }}
                className="mt-1 block rounded-xl border border-slate-300 px-3 py-1.5 text-xs text-slate-900"
              />
            </label>
          </div>
        </div>

        <div className="overflow-x-auto">
          {isLoading ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando historial…</div>
          ) : rows.length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="Sin registros en este rango"
                description="Ajusta las fechas de consulta para revisar tus marcaciones anteriores."
              />
            </div>
          ) : (
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 bg-slate-50/70 text-[11px] font-semibold text-slate-500">
                <tr>
                  <th className="px-4 py-3">Fecha</th>
                  <th className="px-4 py-3">Turno</th>
                  <th className="px-4 py-3">Entrada exacta</th>
                  <th className="px-4 py-3">Salida exacta</th>
                  <th className="px-4 py-3">Retardo</th>
                  <th className="px-4 py-3">Duración</th>
                  <th className="px-4 py-3">Estado</th>
                  <th className="px-4 py-3">Observaciones</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {rows.map((row) => (
                  <tr key={row.id} className="hover:bg-slate-50/80">
                    <td className="tabular-nums px-4 py-3 font-semibold text-slate-900">
                      <span className="inline-flex items-center gap-1.5">
                        <Calendar className="h-3.5 w-3.5 text-slate-400" />
                        {formatShortDate(row.fecha)}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-600">{row.turnoNombre}</td>
                    <td className="tabular-nums px-4 py-3 font-medium text-slate-800">
                      {formatTimestampExact(row.fechaHoraEntrada)}
                    </td>
                    <td className="tabular-nums px-4 py-3 text-slate-700">
                      {formatTimestampExact(row.fechaHoraSalida)}
                    </td>
                    <td className="tabular-nums px-4 py-3 font-semibold text-amber-700">
                      {row.minutosRetardo > 0 ? `+${row.minutosRetardo}m` : '—'}
                    </td>
                    <td className="tabular-nums px-4 py-3 text-slate-600">
                      {formatMinutesDuration(row.minutosTrabajados)}
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge status={row.estado} />
                    </td>
                    <td className="max-w-xs truncate px-4 py-3 text-slate-500">
                      {row.observaciones || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <PaginationBar
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          size={15}
          onPageChange={setPage}
        />
      </div>
    </AppShell>
  );
}
