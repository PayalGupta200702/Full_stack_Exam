import { useEffect, useState } from 'react';
import { api } from '../../api/client';
import type { Scorecard } from '../../types/arena';
import { money, pct } from '../../utils/format';

interface Props {
  open: boolean;
  pitchId: number;
  onClose: () => void;
}

const OUTCOME_TEXT: Record<string, string> = {
  DEAL_CLOSED: 'Deal closed',
  OPEN_OFFERS: 'Offers still open',
  NO_DEAL: 'No deal',
};

export default function ScorecardModal({ open, pitchId, onClose }: Props) {
  const [card, setCard] = useState<Scorecard | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!open) return;
    setCard(null);
    setError('');
    api.scorecard(pitchId).then(setCard).catch((e: Error) => setError(e.message));
  }, [open, pitchId]);

  if (!open) return null;

  function exportJson() {
    if (!card) return;
    const blob = new Blob([JSON.stringify(card, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `scorecard-${card.companyName.replace(/\W+/g, '-').toLowerCase()}.json`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
      <div className="max-h-[92vh] w-full max-w-4xl overflow-y-auto rounded-2xl bg-white text-slate-900 shadow-2xl">
        <div className="no-print flex items-center justify-between border-b border-slate-200 px-6 py-3">
          <h2 className="text-lg font-bold">Pitch scorecard</h2>
          <div className="flex gap-2">
            <button onClick={exportJson} disabled={!card} className="rounded-lg bg-indigo-600 px-3 py-2 text-sm font-semibold text-white hover:bg-indigo-500 disabled:opacity-40">
              Export JSON
            </button>
            <button onClick={() => window.print()} disabled={!card} className="rounded-lg bg-slate-800 px-3 py-2 text-sm font-semibold text-white hover:bg-slate-700 disabled:opacity-40">
              Print / PDF
            </button>
            <button onClick={onClose} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">Close</button>
          </div>
        </div>

        <div id="scorecard-print" className="space-y-6 p-6">
          {error && <p className="rounded bg-red-100 p-3 text-sm text-red-700">{error}</p>}
          {!card && !error && <p className="text-center text-slate-500">Generating scorecard...</p>}
          {card && (
            <>
              <header>
                <h1 className="text-2xl font-bold">{card.companyName}</h1>
                <p className="text-sm text-slate-500">
                  Outcome: <strong>{OUTCOME_TEXT[card.outcome] ?? card.outcome}</strong> | Generated {new Date(card.generatedAt).toLocaleString()}
                </p>
              </header>

              <section>
                <h3 className="mb-2 font-semibold">Audience sentiment</h3>
                <div className="flex items-center gap-4">
                  <div className="text-4xl font-bold text-indigo-600">{card.audienceSentimentScore}%</div>
                  <div className="text-sm text-slate-600">
                    {card.audienceInvest} Invest, {card.audiencePass} Pass
                    {card.audienceInvest + card.audiencePass === 0 && ' (no votes cast)'}
                  </div>
                </div>
              </section>

              <section>
                <h3 className="mb-2 font-semibold">Investor feedback (private notes revealed)</h3>
                {card.investorFeedback.length === 0 && <p className="text-sm text-slate-500">No investor spoke during this pitch.</p>}
                <div className="grid gap-3 sm:grid-cols-2">
                  {card.investorFeedback.map((f) => (
                    <div key={f.investorId} className="rounded-xl border border-slate-200 p-3">
                      <div className="font-semibold">{f.investorName}</div>
                      <div className="text-xs text-indigo-600">{f.archetype}</div>
                      <div className="my-1 inline-block rounded bg-slate-100 px-2 py-0.5 text-xs">{f.finalAction.replace('_', ' ')}</div>
                      <p className="text-sm text-slate-700">{f.privateAssessment}</p>
                    </div>
                  ))}
                </div>
              </section>

              <section>
                <h3 className="mb-2 font-semibold">Deal and counteroffer history</h3>
                {card.dealHistory.length === 0 ? (
                  <p className="text-sm text-slate-500">No offers were made.</p>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left text-sm">
                      <thead className="border-b border-slate-300 text-xs uppercase text-slate-500">
                        <tr>
                          <th className="py-2 pr-3">Investor</th>
                          <th className="pr-3">Original</th>
                          <th className="pr-3">Latest terms</th>
                          <th className="pr-3">Valuation</th>
                          <th className="pr-3">Counters</th>
                          <th>Status</th>
                        </tr>
                      </thead>
                      <tbody>
                        {card.dealHistory.map((o) => (
                          <tr key={o.id} className="border-b border-slate-100">
                            <td className="py-2 pr-3 font-medium">{o.investorName}</td>
                            <td className="pr-3">{money(o.originalAmount)} / {pct(o.originalEquityPercent)}</td>
                            <td className="pr-3">
                              {money(o.amount)} / {pct(o.equityPercent)}
                              {o.royaltyMultiple ? ` + ${o.royaltyMultiple}x royalty` : ''}
                            </td>
                            <td className="pr-3">{money(o.impliedValuation)}</td>
                            <td className="pr-3">{o.counterCount}</td>
                            <td>{o.status}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </section>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
