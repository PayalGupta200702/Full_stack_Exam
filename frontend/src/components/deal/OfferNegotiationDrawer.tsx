import { useEffect, useState } from "react";
import type { OfferDTO } from "../../types/arena";
import { dealApi, formatCountdown, money, pct, previewDeal } from "./dealApi";

type Role = "FOUNDER" | "HOST" | "AUDIENCE" | "ADMIN";

interface Props {
  pitchId: number | string;
  offers: OfferDTO[];
  role: Role;
  open: boolean;
  onClose: () => void;
  /** Called after a successful counter/accept so the parent can refresh offers. */
  onChanged?: (updated: OfferDTO) => void;
}

function useNow(intervalMs = 1000): number {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
  return now;
}

const statusStyle: Record<string, string> = {
  PENDING: "bg-amber-100 text-amber-800",
  COUNTERED: "bg-sky-100 text-sky-800",
  ACCEPTED: "bg-emerald-100 text-emerald-800",
  EXPIRED: "bg-slate-200 text-slate-600",
  REJECTED: "bg-rose-100 text-rose-800",
};

function OfferCard({
  offer,
  role,
  now,
  onChanged,
}: {
  offer: OfferDTO;
  role: Role;
  now: number;
  onChanged?: (o: OfferDTO) => void;
}) {
  const o = offer as any;
  const expiresAt = o.expiresAt ? new Date(o.expiresAt).getTime() : null;
  const msLeft = expiresAt ? expiresAt - now : Infinity;
  const expired = o.status === "EXPIRED" || msLeft <= 0;
  const closed = o.status === "ACCEPTED" || o.status === "REJECTED" || expired;
  const canAct = role === "FOUNDER" && !closed;

  const [showCounter, setShowCounter] = useState(false);
  const [amount, setAmount] = useState<string>(String(o.offerAmount ?? o.amount ?? ""));
  const [equity, setEquity] = useState<string>(String(o.equityPercent ?? ""));
  const [multiple, setMultiple] = useState<string>(
    o.royaltyMultiple ? String(o.royaltyMultiple) : ""
  );
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const amountN = parseFloat(amount);
  const equityN = parseFloat(equity);
  const multipleN = multiple ? parseFloat(multiple) : undefined;
  const preview = previewDeal(amountN, equityN, multipleN);
  const equityInvalid = !(equityN >= 0.1 && equityN <= 100);
  const amountInvalid = !(amountN > 0);

  const baseAmount = o.offerAmount ?? o.amount;

  async function submitCounter() {
    if (equityInvalid || amountInvalid) return;
    setBusy(true);
    setError(null);
    try {
      const updated = await dealApi.counter(o.id, {
        offerAmount: amountN,
        equityPercent: equityN,
        royaltyMultiple: multipleN,
      });
      setShowCounter(false);
      onChanged?.(updated);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function accept() {
    setBusy(true);
    setError(null);
    try {
      const updated = await dealApi.accept(o.id);
      onChanged?.(updated);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <article className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <header className="flex items-start justify-between gap-3">
        <div>
          <h3 className="text-base font-semibold text-slate-900">
            {o.investorName ?? o.investor ?? "Investor"}
          </h3>
          <p className="text-sm text-slate-500">{money(baseAmount)} for {pct(o.equityPercent)}</p>
        </div>
        <div className="flex flex-col items-end gap-1">
          <span
            className={`rounded-full px-2 py-0.5 text-xs font-medium ${
              statusStyle[expired && o.status === "PENDING" ? "EXPIRED" : o.status] ??
              "bg-slate-100 text-slate-700"
            }`}
          >
            {expired && o.status === "PENDING" ? "EXPIRED" : o.status}
          </span>
          {expiresAt && !closed && (
            <span
              className={`font-mono text-sm tabular-nums ${
                msLeft < 15000 ? "text-rose-600" : "text-slate-700"
              }`}
              aria-label="Time left to respond"
            >
              {formatCountdown(msLeft)}
            </span>
          )}
        </div>
      </header>

      <dl className="mt-3 grid grid-cols-3 gap-2 text-sm">
        <div>
          <dt className="text-slate-500">Implied valuation</dt>
          <dd className="font-medium text-slate-900">{money(o.impliedValuation)}</dd>
        </div>
        <div>
          <dt className="text-slate-500">Founder keeps</dt>
          <dd className="font-medium text-slate-900">
            {pct(o.founderRetainedPercent ?? (o.equityPercent != null ? 100 - o.equityPercent : null))}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500">Royalty repayment</dt>
          <dd className="font-medium text-slate-900">
            {o.royaltyMultiple ? `${o.royaltyMultiple}x · ${money(o.royaltyTotal)}` : "None"}
          </dd>
        </div>
      </dl>

      {canAct && (
        <div className="mt-4 flex gap-2">
          <button
            onClick={accept}
            disabled={busy}
            className="rounded-lg bg-emerald-600 px-3 py-2 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            Accept deal
          </button>
          <button
            onClick={() => setShowCounter((v) => !v)}
            disabled={busy}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-50"
          >
            {showCounter ? "Cancel counter" : "Counteroffer"}
          </button>
        </div>
      )}

      {role !== "FOUNDER" && !closed && (
        <p className="mt-3 text-xs text-slate-500">Only the Founder can respond to offers.</p>
      )}

      {showCounter && canAct && (
        <div className="mt-4 rounded-lg bg-slate-50 p-3">
          <div className="grid grid-cols-3 gap-2">
            <label className="text-xs text-slate-600">
              Amount ($)
              <input
                type="number"
                min={1}
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              />
            </label>
            <label className="text-xs text-slate-600">
              Equity (%)
              <input
                type="number"
                step="0.1"
                min={0.1}
                max={100}
                value={equity}
                onChange={(e) => setEquity(e.target.value)}
                className={`mt-1 w-full rounded-md border px-2 py-1.5 text-sm ${
                  equityInvalid ? "border-rose-400" : "border-slate-300"
                }`}
              />
            </label>
            <label className="text-xs text-slate-600">
              Royalty (x)
              <input
                type="number"
                step="0.1"
                min={0}
                value={multiple}
                placeholder="optional"
                onChange={(e) => setMultiple(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              />
            </label>
          </div>

          {equityInvalid && (
            <p className="mt-2 text-xs text-rose-600">Equity must be between 0.1% and 100%.</p>
          )}

          <div className="mt-3 grid grid-cols-3 gap-2 rounded-md border border-dashed border-slate-300 p-2 text-sm">
            <div>
              <div className="text-xs text-slate-500">Valuation</div>
              <div className="font-medium">{money(preview.impliedValuation)}</div>
            </div>
            <div>
              <div className="text-xs text-slate-500">You keep</div>
              <div className="font-medium">{pct(preview.founderRetainedPercent)}</div>
            </div>
            <div>
              <div className="text-xs text-slate-500">Royalty total</div>
              <div className="font-medium">{money(preview.royaltyTotal)}</div>
            </div>
          </div>
          <p className="mt-1 text-[11px] text-slate-400">Preview only. The server confirms final numbers.</p>

          <button
            onClick={submitCounter}
            disabled={busy || equityInvalid || amountInvalid}
            className="mt-3 rounded-lg bg-slate-900 px-3 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
          >
            Send counteroffer
          </button>
        </div>
      )}

      {error && (
        <p role="alert" className="mt-3 text-sm text-rose-600">
          {error}
        </p>
      )}
    </article>
  );
}

export default function OfferNegotiationDrawer({
  pitchId: _pitchId,
  offers,
  role,
  open,
  onClose,
  onChanged,
}: Props) {
  const now = useNow();

  return (
    <aside
      aria-hidden={!open}
      className={`fixed right-0 top-0 z-40 h-full w-full max-w-md transform overflow-y-auto bg-slate-100 shadow-2xl transition-transform duration-200 ${
        open ? "translate-x-0" : "translate-x-full"
      }`}
    >
      <div className="sticky top-0 flex items-center justify-between border-b border-slate-200 bg-slate-100 px-4 py-3">
        <h2 className="text-lg font-semibold text-slate-900">Offers</h2>
        <button
          onClick={onClose}
          className="rounded-md px-2 py-1 text-sm text-slate-600 hover:bg-slate-200"
        >
          Close
        </button>
      </div>

      <div className="space-y-3 p-4">
        {offers.length === 0 ? (
          <p className="text-sm text-slate-500">
            No offers yet. Investors will make offers as the pitch goes on.
          </p>
        ) : (
          offers.map((o) => (
            <OfferCard
              key={(o as any).id}
              offer={o}
              role={role}
              now={now}
              onChanged={onChanged}
            />
          ))
        )}
      </div>
    </aside>
  );
}
