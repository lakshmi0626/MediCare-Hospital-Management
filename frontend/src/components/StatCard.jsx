export default function StatCard({ title, value, subtitle, icon: Icon, tone = 'emerald' }) {
  const toneMap = {
    emerald: 'bg-emerald-50 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300',
    amber: 'bg-amber-50 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300',
    rose: 'bg-rose-50 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300',
    slate: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300',
  };

  const displayValue = value === null || value === undefined ? '—' : value;

  return (
    <div className="card-surface p-5 flex items-start justify-between gap-4">
      <div className="min-w-0">
        <p className="text-xs font-medium uppercase tracking-wider text-slate-500 dark:text-slate-400 truncate" title={title}>
          {title}
        </p>
        <p className="text-2xl font-bold text-slate-900 dark:text-white mt-1.5 tracking-tight">
          {displayValue}
        </p>
        {subtitle && (
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 truncate" title={subtitle}>{subtitle}</p>
        )}
      </div>
      {Icon && (
        <div aria-hidden="true" className={`p-3 rounded-xl shrink-0 ${toneMap[tone] || toneMap.emerald}`}>
          <Icon className="w-5 h-5" />
        </div>
      )}
    </div>
  );
}
