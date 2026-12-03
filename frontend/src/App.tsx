import { useEffect, useState } from 'react';
import { useArenaStream } from './api/useArenaStream';
import PitchSetupForm from './components/stage/PitchSetupForm';
import InvestorPanel from './components/stage/InvestorPanel';
import LiveStageChat from './components/stage/LiveStageChat';
import OfferNegotiationDrawer from './components/deal/OfferNegotiationDrawer';
import AudienceHostBar from './components/deal/AudienceHostBar';
import ScorecardModal from './components/deal/ScorecardModal';
import type { Pitch, Role } from './types/arena';
import { money, pct } from './utils/format';

const ROLES: Role[] = ['FOUNDER', 'HOST', 'AUDIENCE', 'ADMIN'];

function newVoterId(): string {
  // crypto.randomUUID needs a secure context; fall back for http://<lan-ip> demos
  return globalThis.crypto?.randomUUID?.() ?? `v-${Math.random().toString(36).slice(2)}-${Date.now()}`;
}

export default function App() {
  const [pitch, setPitch] = useState<Pitch | null>(null);
  const [role, setRole] = useState<Role>('ADMIN');
  const [voterId] = useState(newVoterId);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [scoreOpen, setScoreOpen] = useState(false);

  const stream = useArenaStream(pitch?.id ?? null);

  // The Host ending the pitch opens the scorecard for everyone
  useEffect(() => {
    if (stream.ended) setScoreOpen(true);
  }, [stream.ended]);

  if (!pitch || pitch.id == null) {
    return (
      <PitchSetupForm
        onStart={(p, r) => {
          setPitch(p);
          setRole(r);
        }}
      />
    );
  }

  const pitchId = pitch.id;
  const activeOffers = stream.offers.filter((o) => o.status === 'PENDING' || o.status === 'COUNTERED').length;

  return (
    <div className="flex min-h-screen flex-col">
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 px-4 py-3">
        <div>
          <h1 className="text-lg font-bold">{pitch.companyName}</h1>
          <p className="text-xs text-slate-400">
            Session #{pitchId} | Ask {money(pitch.askAmount)} for {pct(pitch.equityOffered)}
          </p>
        </div>
        <div className="flex items-center gap-3">
          <span className={`flex items-center gap-1 text-xs ${stream.connected ? 'text-emerald-400' : 'text-red-400'}`}>
            <span className={`h-2 w-2 rounded-full ${stream.connected ? 'bg-emerald-400' : 'bg-red-400'}`} />
            {stream.connected ? 'Live' : 'Reconnecting'}
          </span>
          <select
            value={role}
            onChange={(e) => setRole(e.target.value as Role)}
            className="rounded-lg border border-slate-700 bg-slate-900 px-2 py-1 text-sm"
          >
            {ROLES.map((r) => (
              <option key={r} value={r}>{r.charAt(0) + r.slice(1).toLowerCase()}</option>
            ))}
          </select>
          <button onClick={() => setDrawerOpen(true)} className="relative rounded-lg bg-emerald-600 px-3 py-1.5 text-sm font-semibold hover:bg-emerald-500">
            Offers
            {activeOffers > 0 && (
              <span className="absolute -right-2 -top-2 flex h-5 w-5 items-center justify-center rounded-full bg-amber-400 text-xs font-bold text-slate-950">
                {activeOffers}
              </span>
            )}
          </button>
          {stream.ended && (
            <button onClick={() => setScoreOpen(true)} className="rounded-lg bg-amber-500 px-3 py-1.5 text-sm font-semibold text-slate-950">
              Scorecard
            </button>
          )}
        </div>
      </header>

      <AudienceHostBar
        pitchId={pitchId}
        role={role}
        votes={stream.votes}
        voterId={voterId}
        ended={stream.ended}
        onEnded={() => setScoreOpen(true)}
      />

      <main className="grid flex-1 gap-4 p-4 lg:grid-cols-12">
        <section className="lg:col-span-4">
          <InvestorPanel statuses={stream.statuses} speakerId={stream.speakerId} />
        </section>
        <section className="lg:col-span-8">
          <LiveStageChat pitchId={pitchId} role={role} turns={stream.turns} speakerId={stream.speakerId} ended={stream.ended} />
        </section>
      </main>

      <OfferNegotiationDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        offers={stream.offers}
        role={role}
        onOfferUpdated={stream.upsertOffer}
      />
      <ScorecardModal open={scoreOpen} pitchId={pitchId} onClose={() => setScoreOpen(false)} />
    </div>
  );
}
