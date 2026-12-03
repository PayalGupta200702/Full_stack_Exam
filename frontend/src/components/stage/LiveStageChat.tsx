import { useEffect, useRef, useState } from 'react';
import { api } from '../../api/client';
import { PERSONAS } from '../../types/arena';
import type { Role, TurnEvent } from '../../types/arena';
import { money, pct } from '../../utils/format';

interface Props {
  pitchId: number;
  role: Role;
  turns: TurnEvent[];
  speakerId: string | null;
  ended: boolean;
}

function offerLine(t: TurnEvent) {
  const o = t.offer;
  if (!o) return null;
  return `${money(o.amount)} for ${pct(o.equityPercent)}${o.royaltyMultiple ? ` + ${o.royaltyMultiple}x royalty` : ''}`;
}

/** Shows only public dialogue. Private investor assessments are hidden until the scorecard. */
export default function LiveStageChat({ pitchId, role, turns, speakerId, ended }: Props) {
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const bottom = useRef<HTMLDivElement>(null);

  const canReply = (role === 'FOUNDER' || role === 'ADMIN') && !ended;
  const speaker = PERSONAS.find((p) => p.id === speakerId);

  useEffect(() => {
    bottom.current?.scrollIntoView({ behavior: 'smooth' });
  }, [turns.length, speakerId]);

  async function send() {
    const message = text.trim();
    if (!message || sending) return;
    setSending(true);
    setError('');
    try {
      await api.reply(pitchId, message);
      setText('');
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="flex h-full min-h-[420px] flex-col rounded-2xl border border-slate-800 bg-slate-900/60">
      <div className="flex-1 space-y-3 overflow-y-auto p-4">
        {turns.length === 0 && (
          <p className="pt-10 text-center text-sm text-slate-500">
            The stage is quiet. The Host can trigger the first investor turn, or the Founder can open with a pitch.
          </p>
        )}
        {turns.map((t) => {
          const mine = t.type === 'FOUNDER_REPLY';
          return (
            <div key={t.seq} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
              <div
                className={`max-w-[85%] rounded-2xl px-4 py-2 text-sm ${
                  mine
                    ? 'bg-indigo-500 text-white'
                    : t.type === 'OFFER'
                      ? 'border border-emerald-500/40 bg-emerald-500/10'
                      : t.type === 'OUT'
                        ? 'border border-red-500/30 bg-red-500/10'
                        : 'bg-slate-800'
                }`}
              >
                <div className={`mb-1 text-xs font-semibold ${mine ? 'text-indigo-100' : 'text-indigo-300'}`}>
                  {t.speakerName}
                  {!mine && <span className="ml-2 font-normal text-slate-400">{t.archetype}</span>}
                </div>
                <p className="whitespace-pre-wrap">{t.publicDialogue}</p>
                {t.type === 'OFFER' && (
                  <p className="mt-2 rounded bg-emerald-500/20 px-2 py-1 text-xs font-semibold text-emerald-200">
                    Offer: {offerLine(t)}
                  </p>
                )}
                {t.type === 'OUT' && <p className="mt-1 text-xs font-semibold text-red-300">Out</p>}
              </div>
            </div>
          );
        })}
        {speaker && (
          <p className="animate-pulse text-xs text-slate-400">{speaker.name} is thinking...</p>
        )}
        <div ref={bottom} />
      </div>

      <div className="border-t border-slate-800 p-3">
        {ended ? (
          <p className="text-center text-sm text-slate-400">The pitch has ended.</p>
        ) : canReply ? (
          <div className="flex gap-2">
            <input
              value={text}
              onChange={(e) => setText(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && send()}
              placeholder="Answer the investors..."
              className="flex-1 rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm outline-none focus:border-indigo-400"
            />
            <button
              onClick={send}
              disabled={sending || !text.trim()}
              className="rounded-lg bg-indigo-500 px-4 text-sm font-semibold hover:bg-indigo-400 disabled:opacity-50"
            >
              Send
            </button>
          </div>
        ) : (
          <p className="text-center text-sm text-slate-500">Only the Founder can reply. You are watching as {role.toLowerCase()}.</p>
        )}
        {error && <p className="mt-2 text-xs text-red-300">{error}</p>}
      </div>
    </div>
  );
}
