import { Fragment, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { ChevronDown, ChevronUp, ShieldCheck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { PaginationBar } from '../components/PaginationBar';
import { EmptyState } from '../components/EmptyState';
import { auditoriaApi } from '../api/endpoints';
import { formatTimestampExact } from '../hooks/useServerClock';

const ENTIDADES = [
  '',
  'USUARIOS',
  'DEPARTAMENTOS',
  'EMPLEADOS',
  'TURNOS',
  'EMPLEADO_TURNOS',
  'DIAS_FESTIVOS',
  'TIPOS_NOVEDAD',
  'MARCACIONES',
  'ASISTENCIA_DIARIA',
  'NOVEDADES',
  'REPORTES_GENERADOS',
];

function prettyJson(raw: string | null): string {
  if (!raw) return 'Sin datos';
  try {
    return JSON.stringify(JSON.parse(raw), null, 2);
  } catch {
    return raw;
  }
}

export function AuditoriaPage() {
  const [entidad, setEntidad] = useState('');
  const [page, setPage] = useState(0);
  const [expandedId, setExpandedId] = useState<number | null>(null);

  const { data: auditoriaPage, isLoading } = useQuery({
    queryKey: ['auditoria', entidad, page],
    queryFn: () => auditoriaApi.listar({ entidad: entidad || undefined, page, size: 20 }),
  });

  const rows = auditoriaPage?.content ?? [];
  const pageNum = auditoriaPage?.page?.number ?? auditoriaPage?.number ?? 0;
  const totalPages = auditoriaPage?.page?.totalPages ?? auditoriaPage?.totalPages ?? 1;
  const totalElements = auditoriaPage?.page?.totalElements ?? auditoriaPage?.totalElements ?? rows.length;
  const pageSize = auditoriaPage?.page?.size ?? auditoriaPage?.size ?? 20;

  return (
    <AppShell title="Auditoría del Sistema">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
        <div className="flex items-center gap-2.5 text-xs text-slate-600">
          <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-50 text-navy-800">
            <ShieldCheck className="h-4 w-4" />
          </span>
          <div>
            <div className="font-bold text-slate-900">Bitácora inmutable de eventos críticos (JSONB)</div>
            <div>Solo lectura para Administrador del Sistema · Registro automático de cambios y ajustes.</div>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <label htmlFor="audit-entidad" className="text-xs font-semibold text-slate-700">
            Entidad
          </label>
          <select
            id="audit-entidad"
            value={entidad}
            onChange={(e) => {
              setEntidad(e.target.value);
              setPage(0);
            }}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-800"
          >
            <option value="">Todas las entidades</option>
            {ENTIDADES.filter(Boolean).map((ent) => (
              <option key={ent} value={ent}>
                {ent}
              </option>
            ))}
          </select>
        </div>
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white shadow-xs">
        {isLoading ? (
          <div className="p-8 text-center text-sm text-slate-500">Cargando eventos de auditoría...</div>
        ) : rows.length === 0 ? (
          <div className="p-6">
            <EmptyState
              title="Sin eventos de auditoría"
              description="No se encontraron registros para el filtro de entidad seleccionado."
            />
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                    <th className="px-4 py-3">Fecha y hora</th>
                    <th className="px-4 py-3">Entidad</th>
                    <th className="px-4 py-3">Acción</th>
                    <th className="px-4 py-3">Usuario ID</th>
                    <th className="px-4 py-3">IP Origen</th>
                    <th className="px-4 py-3 text-right">Detalle JSONB</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {rows.map((ev) => {
                    const isOpen = expandedId === ev.id;
                    return (
                      <Fragment key={ev.id}>
                        <tr className="hover:bg-slate-50/70">
                          <td className="tabular-nums px-4 py-3 text-xs font-medium text-slate-800">
                            {formatTimestampExact(ev.creadoEn)}
                          </td>
                          <td className="px-4 py-3">
                            <span className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-bold text-slate-800">
                              {ev.entidad}
                            </span>
                            {ev.entidadId !== null && (
                              <span className="tabular-nums ml-1.5 text-xs text-slate-500">
                                #{ev.entidadId}
                              </span>
                            )}
                          </td>
                          <td className="px-4 py-3 text-xs font-semibold text-navy-900">{ev.accion}</td>
                          <td className="tabular-nums px-4 py-3 text-xs text-slate-600">
                            {ev.usuarioId ?? 'Sistema'}
                          </td>
                          <td className="tabular-nums px-4 py-3 text-xs text-slate-500">
                            {ev.ipOrigen ?? '—'}
                          </td>
                          <td className="px-4 py-3 text-right">
                            <button
                              type="button"
                              onClick={() => setExpandedId(isOpen ? null : ev.id)}
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                            >
                              {isOpen ? (
                                <>
                                  Ocultar JSON
                                  <ChevronUp className="h-3.5 w-3.5" />
                                </>
                              ) : (
                                <>
                                  Ver JSON
                                  <ChevronDown className="h-3.5 w-3.5" />
                                </>
                              )}
                            </button>
                          </td>
                        </tr>
                        {isOpen && (
                          <tr className="bg-slate-50/90">
                            <td colSpan={6} className="px-4 py-4">
                              <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                                <div>
                                  <div className="mb-1.5 text-[11px] font-bold text-slate-500 uppercase">
                                    Datos anteriores
                                  </div>
                                  <pre className="max-h-60 overflow-auto rounded-xl border border-slate-200 bg-white p-3 font-mono text-[11px] text-slate-700">
                                    {prettyJson(ev.datosAnteriores)}
                                  </pre>
                                </div>
                                <div>
                                  <div className="mb-1.5 text-[11px] font-bold text-slate-500 uppercase">
                                    Datos nuevos
                                  </div>
                                  <pre className="max-h-60 overflow-auto rounded-xl border border-slate-200 bg-white p-3 font-mono text-[11px] text-slate-800">
                                    {prettyJson(ev.datosNuevos)}
                                  </pre>
                                </div>
                              </div>
                            </td>
                          </tr>
                        )}
                      </Fragment>
                    );
                  })}
                </tbody>
              </table>
            </div>

            <PaginationBar
              page={pageNum}
              totalPages={totalPages}
              totalElements={totalElements}
              size={pageSize}
              onPageChange={setPage}
            />
          </>
        )}
      </section>
    </AppShell>
  );
}
