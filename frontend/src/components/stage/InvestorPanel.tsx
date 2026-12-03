import { PERSONAS } from '../../types/arena';
import type { InvestorStatus } from '../../types/arena';

interface Props {
  statuses: Record<string, InvestorStatus>;
  speakerId: string | null;
}

const BADGE: Record<InvestorStatus, string> = {
  Listening: 'bg-slate-700 text-slate-200',
  Questioning: 'bg-amber-500/20 text-amber-300',
  'Offer Made': 'bg-emerald-500/20 text-emerald-300',
  Out: 'bg-red-500/20 text-red-300',
};

function initials(name: string) {
  return name.split(' ').filter((p) => /^[A-Za-z]/.test(p) && !p.endsWith('.')).map((p) => p[0]).slice(0, 2).join('');
}

export default function InvestorPanel({ statuses, speakerId }: Props) {
  return (
    <div className="space-y-3">
      <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-400">Investor panel</h2>
      {PERSONAS.map((p) => {
        const status = statuses[p.id] ?? 'Listening';
        const speaking = speakerId === p.id;
        return (
          <div
            key={p.id}
            className={`flex items-center gap-3 rounded-xl border p-3 transition ${
              speaking ? 'border-indigo-400 bg-indigo-500/10 ring-2 ring-indigo-400/40' : 'border-slate-800 bg-slate-900/60'
            } ${status === 'Out' ? 'opacity-50' : ''}`}
          >
            <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full font-bold ${speaking ? 'animate-pulse bg-indigo-500' : 'bg-slate-700'}`}>
              {initials(p.name)}
            </div>
            <div className="min-w-0 flex-1">
              <div className="truncate font-semibold">{p.name}</div>
              <div className="truncate text-xs text-indigo-300">{p.archetype}</div>
              <div className="truncate text-xs text-slate-500">{p.blurb}</div>
            </div>
            <span className={`whitespace-nowrap rounded-full px-2 py-1 text-xs font-medium ${BADGE[status]}`}>
              {speaking ? 'Speaking' : status}
            </span>
          </div>
        );
      })}
    </div>
  );
}
