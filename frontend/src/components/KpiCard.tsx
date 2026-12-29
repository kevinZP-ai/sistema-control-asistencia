interface KpiCardProps {
  label: string;
  value: string | number;
  badgeText?: string;
  tone?: 'emerald' | 'amber' | 'red' | 'sky' | 'navy';
}

const TONE_MAP = {
  emerald: { dot: 'bg-emerald-500', pill: 'bg-emerald-50 text-emerald-700', val: 'text-emerald-700' },
  amber: { dot: 'bg-amber-500', pill: 'bg-amber-50 text-amber-800', val: 'text-amber-700' },
  red: { dot: 'bg-red-500', pill: 'bg-red-50 text-red-700', val: 'text-red-700' },
  sky: { dot: 'bg-sky-500', pill: 'bg-sky-50 text-sky-700', val: 'text-sky-700' },
  navy: { dot: 'bg-navy-800', pill: 'bg-blue-50 text-navy-800', val: 'text-slate-900' },
};

export function KpiCard({ label, value, badgeText, tone = 'navy' }: KpiCardProps) {
  const styles = TONE_MAP[tone];
  return (
    <div className="rounded-xl border border-slate-200 bg-white px-4 py-4 shadow-xs">
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-medium text-slate-600">{label}</span>
        <span className={`h-2 w-2 rounded-full ${styles.dot}`} aria-hidden="true" />
      </div>
      <div className="mt-3 flex items-baseline justify-between gap-2">
        <span className={`tabular-nums text-2xl font-extrabold tracking-tight ${styles.val}`}>
          {value}
        </span>
        {badgeText && (
          <span className={`tabular-nums rounded-full px-2 py-0.5 text-xs font-semibold ${styles.pill}`}>
            {badgeText}
          </span>
        )}
      </div>
    </div>
  );
}
