import { useCallback, useEffect, useState } from 'react';
import { openStream } from './client';
import { PERSONAS } from '../types/arena';
import type { InvestorStatus, Offer, TurnEvent, VoteTally } from '../types/arena';

const initialStatuses = (): Record<string, InvestorStatus> =>
  Object.fromEntries(PERSONAS.map((p) => [p.id, 'Listening' as InvestorStatus]));

/** One shared SSE connection for the whole stage. Private investor notes never arrive here. */
export function useArenaStream(pitchId: number | null) {
  const [turns, setTurns] = useState<TurnEvent[]>([]);
  const [offers, setOffers] = useState<Offer[]>([]);
  const [statuses, setStatuses] = useState<Record<string, InvestorStatus>>(initialStatuses);
  const [speakerId, setSpeakerId] = useState<string | null>(null);
  const [votes, setVotes] = useState<VoteTally>({ invest: 0, pass: 0, investPercent: 0 });
  const [ended, setEnded] = useState(false);
  const [connected, setConnected] = useState(false);

  const upsertOffer = useCallback((o: Offer) => {
    setOffers((prev) => (prev.some((x) => x.id === o.id) ? prev.map((x) => (x.id === o.id ? o : x)) : [...prev, o]));
  }, []);

  useEffect(() => {
    if (pitchId == null) return;
    setTurns([]);
    setOffers([]);
    setStatuses(initialStatuses());
    setSpeakerId(null);
    setVotes({ invest: 0, pass: 0, investPercent: 0 });
    setEnded(false);

    const close = openStream(pitchId, {
      onOpen: () => setConnected(true),
      onError: () => setConnected(false),
      onSnapshot: (s) => {
        setTurns(s.turns);
        setOffers(s.offers);
        setStatuses(s.statuses);
        setVotes(s.votes);
        setEnded(s.ended);
      },
      onTurn: (t) =>
        setTurns((prev) => (prev.some((x) => x.seq === t.seq) ? prev : [...prev, t].sort((a, b) => a.seq - b.seq))),
      onOffer: upsertOffer,
      onStatus: (e) => {
        setStatuses(e.statuses);
        setSpeakerId(e.speakerId);
      },
      onVote: setVotes,
      onEnd: () => setEnded(true),
    });
    return close;
  }, [pitchId, upsertOffer]);

  return { turns, offers, statuses, speakerId, votes, ended, connected, upsertOffer };
}
