import { useEffect, useState } from 'react';
import { api } from '../../api/client';
import type { Offer, Role } from '../../types/arena';
import { mmss, money, pct } from '../../utils/format';

interface Props {
  open: boolean;
  onClose: () => void;
  offers: Offer[];
  role: Role;
  onOfferUpdated: (o: Offer) => void;
}

function useNow() {
  const [now, setNow] = useState(Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(id);
  }, []);
  return now;
}

const STATUS_STYLE: Record<string, string> = {
  PENDING: 'bg-amber-500/20 text-amber-300',
  COUNTERED: 'bg-sky-500/20 text-sky-300',
  ACCEPTED: 'bg-emerald-500/20 text-emerald-300',
  EXPIRED: 'bg-slate-600/40 text-slate-300',
  WITHDRAWN: 'bg-slate-600/40 text-slate-300',
};

function OfferCard({ offer, canAct, now, onUpdated }: { offer: Offer; canAct: boolean; now: number; onUpdated: (o: Offer) => void }) {
  const remaining = Date.parse(offer.expiresAt) - now;
  const live = (offer.status === 'PENDING' || offer.status === 'COUNTERED') && remaining > 0;

  const [countering, setCountering] = useState(false);
  const [amount, setAmount] = useState('');
  const [equity, setEquity] = useState('');
  const [royalty, setRoyalty] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  function startCounter() {
    setAmount(String(offer.amount));
    setEquity(String(offer.equityPercent));
    setRoyalty(offer.royaltyMultiple == null ? '' : String(offer.royaltyMultiple));
    setError('');
    setCountering(true);
  }

  // Live client-side preview (the server recalculates the real numbers on submit)
  const amt = Number(amount);
  const eq = Number(equity);
  const roy = royalty === '' ? null : Number(royalty);
  const valid = amt > 0 && eq >= 0.1 && eq <= 100 && (roy == null || roy >= 0);
  const previewValuation = valid ? (amt * 100) / eq : 0;
  const previewRetained = valid ? 100 - eq : 0;
  const previewRoyalty = valid && roy != null ? amt * roy : 0;

  async function submitCounter() {
    if (!valid) {
      setError('Amount must be above 0 and equity between 0.1% and 100%');
      return;
    }
    setBusy(true);
    setError('');
    try {
      onUpdated(await api.counter(offer.id, { amount: amt, equityPercent: eq, royaltyMultiple: roy }));
      setCountering(false);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function accept() {
    setBusy(true);
    setError('');
    try {
      onUpdated(await api.accept(offer.id));
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const input = 'w-full rounded border border-slate-700 bg-slate-950 px-2 py-1 text-sm outline-none focus:border-indigo-400';

  return (
    <div className="space-y-3 rounded-xl border border-slate-800 bg-slate-900 p-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <div className="font-semibold">{offer.investorName}</div>
          <div className="text-xs text-slate-400">
            {offer.counterCount > 0 ? `Countered ${offer.counterCount}x` : 'Opening offer'}
          </div>
        </div>
        <div className="text-right">
          <span className={`rounded-full px-2 py-1 text-xs font-medium ${STATUS_STYLE[offer.status] ?? ''}`}>{offer.status}</span>
          {live && <div className="mt-1 font-mono text-sm text-amber-300">{mmss(remaining)}</div>}
        </div>
      </div>

      <div className="grid grid-cols-2 gap-2 text-sm">
        <Stat label="Investment" value={money(offer.amount)} />
        <Stat label="Equity" value={pct(offer.equityPercent)} />
        <Stat label="Implied valuation" value={money(offer.impliedValuation)} />
        <Stat label="Founder keeps" value={pct(offer.founderRetainedPercent)} />
        {offer.royaltyMultiple ? <Stat label={`Royalty (${offer.royaltyMultiple}x)`} value={money(offer.royaltyTotal)} /> : null}
      </div>

      {offer.royaltyScenarios.length > 0 && (
        <div className="rounded-lg bg-slate-800/60 p-2 text-xs text-slate-300">
          <div className="mb-1 font-semibold text-slate-200">Royalty repayment scenarios</div>
          {offer.royaltyScenarios.map((s) => (
            <div key={s.revenueSharePercent} className="flex justify-between">
              <span>{s.revenueSharePercent}% of revenue ({money(s.annualDeduction)}/yr)</span>
              <span>{s.yearsToRepay == null ? 'n/a' : `${s.yearsToRepay} yrs`}</span>
            </div>
          ))}
        </div>
      )}

      {offer.counterCount > 0 && (
        <p className="text-xs text-slate-500">
          Original: {money(offer.originalAmount)} for {pct(offer.originalEquityPercent)}
        </p>
      )}

      {canAct && live && !countering && (
        <div className="flex gap-2">
          <button onClick={accept} disabled={busy} className="flex-1 rounded-lg bg-emerald-500 px-3 py-2 text-sm font-semibold text-slate-950 hover:bg-emerald-400 disabled:opacity-50">
            Accept deal
          </button>
          <button onClick={startCounter} disabled={busy} className="flex-1 rounded-lg border border-slate-600 px-3 py-2 text-sm font-semibold hover:border-indigo-400 disabled:opacity-50">
            Counteroffer
          </button>
        </div>
      )}

      {countering && (
        <div className="space-y-3 rounded-lg border border-indigo-500/40 bg-indigo-500/5 p-3">
          <div className="grid grid-cols-3 gap-2">
            <label className="text-xs text-slate-400">
              Amount ($)
              <input className={input} type="number" min={1} value={amount} onChange={(e) => setAmount(e.target.value)} />
            </label>
            <label className="text-xs text-slate-400">
              Equity (%)
              <input className={input} type="number" min={0.1} max={100} step={0.1} value={equity} onChange={(e) => setEquity(e.target.value)} />
            </label>
            <label className="text-xs text-slate-400">
              Royalty (x)
              <input className={input} type="number" min={0} step={0.1} value={royalty} onChange={(e) => setRoyalty(e.target.value)} />
            </label>
          </div>
          <div className="grid grid-cols-3 gap-2 text-xs">
            <Stat label="Valuation" value={valid ? money(previewValuation) : '-'} />
            <Stat label="Founder keeps" value={valid ? pct(previewRetained) : '-'} />
            <Stat label="Royalty total" value={valid && roy != null ? money(previewRoyalty) : '-'} />
          </div>
          <div className="flex gap-2">
            <button onClick={submitCounter} disabled={busy || !valid} className="flex-1 rounded-lg bg-indigo-500 px-3 py-2 text-sm font-semibold hover:bg-indigo-400 disabled:opacity-50">
              Send counteroffer
            </button>
            <button onClick={() => setCountering(false)} className="rounded-lg border border-slate-600 px-3 py-2 text-sm">
              Cancel
            </button>
          </div>
        </div>
      )}

      {error && <p className="text-xs text-red-300">{error}</p>}
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-lg bg-slate-800/60 px-2 py-1">
      <div className="text-[10px] uppercase tracking-wide text-slate-400">{label}</div>
      <div className="font-semibold">{value}</div>
    </div>
  );
}

export default function OfferNegotiationDrawer({ open, onClose, offers, role, onOfferUpdated }: Props) {
  const now = useNow();
  const canAct = role === 'FOUNDER' || role === 'ADMIN';

  return (
    <>
      {open && <div className="fixed inset-0 z-30 bg-black/50" onClick={onClose} />}
      <aside
        className={`fixed right-0 top-0 z-40 flex h-full w-full max-w-md flex-col border-l border-slate-800 bg-slate-950 shadow-2xl transition-transform duration-300 ${
          open ? 'translate-x-0' : 'translate-x-full'
        }`}
      >
        <div className="flex items-center justify-between border-b border-slate-800 p-4">
          <h2 className="text-lg font-semibold">Offers ({offers.length})</h2>
          <button onClick={onClose} className="rounded px-2 py-1 text-slate-400 hover:bg-slate-800">Close</button>
        </div>
        <div className="flex-1 space-y-3 overflow-y-auto p-4">
          {offers.length === 0 && <p className="pt-10 text-center text-sm text-slate-500">No offers yet. Keep pitching!</p>}
          {offers.map((o) => (
            <OfferCard key={o.id} offer={o} canAct={canAct} now={now} onUpdated={onOfferUpdated} />
          ))}
          {!canAct && offers.length > 0 && <p className="text-center text-xs text-slate-500">Only the Founder can counter or accept.</p>}
        </div>
      </aside>
    </>
  );
}
