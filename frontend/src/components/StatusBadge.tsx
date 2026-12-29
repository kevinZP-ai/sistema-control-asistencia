import type { EstadoAsistencia, EstadoEmpleado, EstadoNovedad } from '../types/api';

type AnyStatus = EstadoAsistencia | EstadoEmpleado | EstadoNovedad | 'SIN_REGISTRO';

const STYLES: Record<AnyStatus, { bg: string; dot: string; label: string }> = {
  PRESENTE: { bg: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500', label: 'Presente' },
  RETARDO: { bg: 'bg-amber-50 text-amber-800 border-amber-200', dot: 'bg-amber-500', label: 'Retardo' },
  AUSENTE: { bg: 'bg-red-50 text-red-700 border-red-200', dot: 'bg-red-500', label: 'Ausente' },
  JUSTIFICADO: { bg: 'bg-sky-50 text-sky-700 border-sky-200', dot: 'bg-sky-500', label: 'Justificado' },
  INCOMPLETO: { bg: 'bg-slate-100 text-slate-700 border-slate-300', dot: 'bg-slate-500', label: 'Incompleto' },
  SALIDA_ANTICIPADA: { bg: 'bg-orange-50 text-orange-800 border-orange-200', dot: 'bg-orange-500', label: 'Salida anticipada' },
  ACTIVO: { bg: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500', label: 'Activo' },
  INACTIVO: { bg: 'bg-red-50 text-red-700 border-red-200', dot: 'bg-red-500', label: 'Inactivo' },
  SUSPENDIDO: { bg: 'bg-amber-50 text-amber-800 border-amber-200', dot: 'bg-amber-500', label: 'Suspendido' },
  PENDIENTE: { bg: 'bg-amber-50 text-amber-800 border-amber-200', dot: 'bg-amber-500', label: 'Pendiente' },
  APROBADA: { bg: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500', label: 'Aprobada' },
  RECHAZADA: { bg: 'bg-red-50 text-red-700 border-red-200', dot: 'bg-red-500', label: 'Rechazada' },
  CANCELADA: { bg: 'bg-slate-100 text-slate-600 border-slate-200', dot: 'bg-slate-400', label: 'Cancelada' },
  SIN_REGISTRO: { bg: 'bg-slate-50 text-slate-500 border-slate-200', dot: 'bg-slate-400', label: 'Sin registro' },
};

export function StatusBadge({ status }: { status: AnyStatus | null | undefined }) {
  const cfg = STYLES[status ?? 'SIN_REGISTRO'];
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-semibold whitespace-nowrap ${cfg.bg}`}
    >
      <span className={`h-1.5 w-1.5 rounded-full ${cfg.dot}`} aria-hidden="true" />
      {cfg.label}
    </span>
  );
}
