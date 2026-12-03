import { useState } from 'react';
import { api } from '../../api/client';
import type { Role, VoteTally } from '../../types/arena';

interface Props {
  pitchId: number;
  role: Role;
  votes: VoteTally;
  voterId: string;
  ended: boolean;
  onEnded: () => void;
}

export default function AudienceHostBar({ pitchId, role, votes, voterId, ended, onEnded }: Props) {
  const [myVote, setMyVote] = useState<'INVEST' | 'PASS' | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const canVote = (role === 'AUDIENCE' || role === 'ADMIN') && !ended;
  const isHost = (role === 'HOST' || role === 'ADMIN') && !ended;
  const total = votes.invest + votes.pass;
  const investWidth = total === 0 ? 50 : votes.investPercent;

  async function run(fn: () => Promise<unknown>) {
    setBusy(true);
    setError('');
    try {
      await fn();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const vote = (choice: 'INVEST' | 'PASS') =>
    run(async () => {
      await api.vote(pitchId, choice, voterId);
      setMyVote(choice);
    });

  return (
    <div className="flex flex-wrap items-center gap-4 border-b border-slate-800 bg-slate-900/80 px-4 py-3">
      <div className="min-w-[260px] flex-1">
        <div className="mb-1 flex justify-between text-xs text-slate-400">
          <span>Invest {votes.invest}</span>
          <span>Audience sentiment{total > 0 ? ` (${votes.investPercent}% invest)` : ''}</span>
          <span>Pass {votes.pass}</span>
        </div>
        <div className="flex h-3 overflow-hidden rounded-full bg-slate-700">
          <div className="bg-emerald-500 transition-all" style={{ width: `${investWidth}%` }} />
          <div className="flex-1 bg-red-500" />
        </div>
      </div>

      {canVote && (
        <div className="flex gap-2">
          <button
            onClick={() => vote('INVEST')}
            disabled={busy}
            className={`rounded-lg px-4 py-2 text-sm font-semibold ${myVote === 'INVEST' ? 'bg-emerald-400 text-slate-950' : 'bg-emerald-600 hover:bg-emerald-500'}`}
          >
            Invest
          </button>
          <button
            onClick={() => vote('PASS')}
            disabled={busy}
            className={`rounded-lg px-4 py-2 text-sm font-semibold ${myVote === 'PASS' ? 'bg-red-400 text-slate-950' : 'bg-red-600 hover:bg-red-500'}`}
          >
            Pass
          </button>
        </div>
      )}

      {isHost && (
        <div className="flex gap-2">
          <button
            onClick={() => run(() => api.nextTurn(pitchId))}
            disabled={busy}
            className="rounded-lg border border-indigo-400 px-4 py-2 text-sm font-semibold hover:bg-indigo-500/20 disabled:opacity-50"
          >
            Next investor turn
          </button>
          <button
            onClick={() =>
              run(async () => {
                await api.endPitch(pitchId);
                onEnded();
              })
            }
            disabled={busy}
            className="rounded-lg bg-amber-500 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-amber-400 disabled:opacity-50"
          >
            End pitch &amp; scorecard
          </button>
        </div>
      )}

      {error && <span className="text-xs text-red-300">{error}</span>}
    </div>
  );
}
