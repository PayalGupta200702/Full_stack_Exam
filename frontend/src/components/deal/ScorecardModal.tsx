import { useEffect, useState } from "react";
import type { ScorecardDTO } from "../../types/arena";
import { dealApi, money, pct } from "./dealApi";

interface Props {
  pitchId: number | string;
  open: boolean;
  onClose: () => void;
}

export default function ScorecardModal({ pitchId, open, onClose }: Props) {
  const [data, setData] = useState<ScorecardDTO | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    let cancelled = false;
    setLoading(true);
    setError(null);
    dealApi
      .scorecard(pitchId)
      .then((d) => !cancelled && setData(d))
      .catch((e) => !cancelled && setError((e as Error).message))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, [open, pitchId]);

  if (!open) return null;

  const sc = data as any;
  const feedback: any[] = sc?.investorFeedback ?? sc?.feedback ?? [];
  const history: any[] = sc?.dealHistory ?? sc?.offers ?? [];
  const invest = sc?.audienceInvest ?? sc?.investVotes ?? 0;
  const pass = sc?.audiencePass ?? sc?.passVotes ?? 0;
  const total = invest + pass;
  const sentiment =
    sc?.audienceSentiment ?? (total ? Math.round((invest / total) * 100) : null);

  function exportJson() {
    if (!data) return;
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `scorecard-${pitchId}.json`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 print:static print:bg-white print:p-0"
      role="dialog"
      aria-modal="true"
      aria-label="Pitch scorecard"
    >
      <div className="max-h-[90vh] w-full max-w-4xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl print:max-h-none print:shadow-none">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 className="text-2xl font-semibold text-slate-900">Pitch scorecard</h2>
            {sc?.companyName && <p className="text-slate-500">{sc.companyName}</p>}
          </div>
          <div className="flex gap-2 print:hidden">
            <button
              onClick={exportJson}
              disabled={!data}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm hover:bg-slate-50 disabled:opacity-50"
            >
              Download JSON
            </button>
            <button
              onClick={() => window.print()}
              disabled={!data}
              className="rounded-lg bg-slate-900 px-3 py-2 text-sm text-white hover:bg-slate-700 disabled:opacity-50"
            >
              Print / save PDF
            </button>
            <button
              onClick={onClose}
              className="rounded-lg px-3 py-2 text-sm text-slate-600 hover:bg-slate-100"
            >
              Close
            </button>
          </div>
        </div>

        {loading && <p className="mt-6 text-slate-500">Building your scorecard…</p>}
        {error && (
          <p role="alert" className="mt-6 text-rose-600">
            Couldn't load the scorecard: {error}
          </p>
        )}

        {data && (
          <>
            <section className="mt-6">
              <h3 className="text-lg font-medium text-slate-900">Audience sentiment</h3>
              <div className="mt-2 flex items-center gap-4">
                <div className="text-4xl font-semibold text-slate-900">
                  {sentiment == null ? "—" : `${sentiment}%`}
                </div>
                <p className="text-sm text-slate-600">
                  {invest} would invest, {pass} would pass
                </p>
              </div>
            </section>

            <section className="mt-6">
              <h3 className="text-lg font-medium text-slate-900">Investor feedback</h3>
              <div className="mt-3 grid gap-3 md:grid-cols-2">
                {feedback.length === 0 && (
                  <p className="text-sm text-slate-500">No investor feedback recorded.</p>
                )}
                {feedback.map((f, i) => (
                  <article key={i} className="rounded-xl border border-slate-200 p-4">
                    <header className="flex items-center justify-between">
                      <h4 className="font-medium text-slate-900">
                        {f.investorName ?? f.persona ?? `Investor ${i + 1}`}
                      </h4>
                      {f.verdict && (
                        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs text-slate-700">
                          {f.verdict}
                        </span>
                      )}
                    </header>
                    {f.publicFeedback && (
                      <p className="mt-2 text-sm text-slate-700">{f.publicFeedback}</p>
                    )}
                    {(f.privateNote ?? f.privateAssessment) && (
                      <div className="mt-3 rounded-lg bg-amber-50 p-3">
                        <p className="text-xs font-medium text-amber-800">What they thought privately</p>
                        <p className="mt-1 text-sm text-amber-900">
                          {f.privateNote ?? f.privateAssessment}
                        </p>
                      </div>
                    )}
                  </article>
                ))}
              </div>
            </section>

            <section className="mt-6">
              <h3 className="text-lg font-medium text-slate-900">Deal history</h3>
              <div className="mt-3 overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-slate-200 text-slate-500">
                    <tr>
                      <th className="py-2 pr-4 font-medium">Investor</th>
                      <th className="py-2 pr-4 font-medium">Amount</th>
                      <th className="py-2 pr-4 font-medium">Equity</th>
                      <th className="py-2 pr-4 font-medium">Valuation</th>
                      <th className="py-2 pr-4 font-medium">Royalty</th>
                      <th className="py-2 font-medium">Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {history.length === 0 && (
                      <tr>
                        <td colSpan={6} className="py-3 text-slate-500">
                          No offers were made.
                        </td>
                      </tr>
                    )}
                    {history.map((o, i) => (
                      <tr key={o.id ?? i} className="border-b border-slate-100">
                        <td className="py-2 pr-4">{o.investorName ?? o.investor ?? "—"}</td>
                        <td className="py-2 pr-4">{money(o.offerAmount ?? o.amount)}</td>
                        <td className="py-2 pr-4">{pct(o.equityPercent)}</td>
                        <td className="py-2 pr-4">{money(o.impliedValuation)}</td>
                        <td className="py-2 pr-4">
                          {o.royaltyMultiple ? `${o.royaltyMultiple}x` : "—"}
                        </td>
                        <td className="py-2">{o.status}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          </>
        )}
      </div>
    </div>
  );
}
