import { useState } from "react";
import { dealApi } from "./dealApi";

type Role = "FOUNDER" | "HOST" | "AUDIENCE" | "ADMIN";

interface Props {
  pitchId: number | string;
  role: Role;
  /** Live tallies, usually pushed from the SSE stream. */
  invest: number;
  pass: number;
  onNextTurn?: () => void;
  /** Called after the pitch ends so the parent can open the ScorecardModal. */
  onPitchEnded?: () => void;
}

export default function AudienceHostBar({
  pitchId,
  role,
  invest,
  pass,
  onNextTurn,
  onPitchEnded,
}: Props) {
  const [myVote, setMyVote] = useState<"INVEST" | "PASS" | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const total = invest + pass;
  const investPct = total === 0 ? 50 : Math.round((invest / total) * 100);

  const canVote = role === "AUDIENCE" || role === "ADMIN";
  const isHost = role === "HOST" || role === "ADMIN";

  async function run(action: () => Promise<unknown>, after?: () => void) {
    setBusy(true);
    setError(null);
    try {
      await action();
      after?.();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const vote = (v: "INVEST" | "PASS") =>
    run(() => dealApi.vote(pitchId, v), () => setMyVote(v));

  return (
    <div className="w-full border-t border-slate-200 bg-white px-4 py-3">
      <div className="mx-auto flex max-w-5xl flex-wrap items-center gap-4">
        <div className="min-w-[260px] flex-1">
          <div className="mb-1 flex justify-between text-xs text-slate-600">
            <span>Invest {investPct}% ({invest})</span>
            <span>Pass {100 - investPct}% ({pass})</span>
          </div>
          <div
            className="flex h-3 overflow-hidden rounded-full bg-rose-200"
            role="img"
            aria-label={`Audience: ${investPct}% invest, ${100 - investPct}% pass`}
          >
            <div
              className="h-full bg-emerald-500 transition-all duration-300"
              style={{ width: `${investPct}%` }}
            />
          </div>
        </div>

        {canVote && (
          <div className="flex gap-2">
            <button
              onClick={() => vote("INVEST")}
              disabled={busy}
              aria-pressed={myVote === "INVEST"}
              className={`rounded-lg px-4 py-2 text-sm font-medium disabled:opacity-50 ${
                myVote === "INVEST"
                  ? "bg-emerald-600 text-white"
                  : "border border-emerald-600 text-emerald-700 hover:bg-emerald-50"
              }`}
            >
              Invest
            </button>
            <button
              onClick={() => vote("PASS")}
              disabled={busy}
              aria-pressed={myVote === "PASS"}
              className={`rounded-lg px-4 py-2 text-sm font-medium disabled:opacity-50 ${
                myVote === "PASS"
                  ? "bg-rose-600 text-white"
                  : "border border-rose-600 text-rose-700 hover:bg-rose-50"
              }`}
            >
              Pass
            </button>
          </div>
        )}

        {isHost && (
          <div className="flex gap-2">
            <button
              onClick={() => run(() => dealApi.nextTurn(pitchId), onNextTurn)}
              disabled={busy}
              className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
            >
              Next investor turn
            </button>
            <button
              onClick={() => run(() => dealApi.endPitch(pitchId), onPitchEnded)}
              disabled={busy}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-50"
            >
              End pitch and get scorecard
            </button>
          </div>
        )}

        {role === "FOUNDER" && (
          <p className="text-xs text-slate-500">Founders watch the vote but can't cast one.</p>
        )}
      </div>

      {error && (
        <p role="alert" className="mx-auto mt-2 max-w-5xl text-sm text-rose-600">
          {error}
        </p>
      )}
    </div>
  );
}
