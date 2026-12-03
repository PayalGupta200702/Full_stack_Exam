import type {
  CounterRequest, Offer, Pitch, Scorecard, StageSnapshot, StatusEvent, TurnEvent, VoteTally,
} from '../types/arena';

// In dev, Vite proxies /api to http://localhost:8080. Set VITE_API_BASE to point elsewhere.
const BASE: string = import.meta.env.VITE_API_BASE ?? '';

async function req<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, init);
  if (!res.ok) {
    let message = `${res.status} ${res.statusText}`;
    try {
      const body = await res.json();
      if (body?.message) message = body.message;
    } catch {
      /* ignore non-JSON error bodies */
    }
    throw new Error(message);
  }
  if (res.status === 204 || res.status === 202) {
    const text = await res.text();
    return (text ? JSON.parse(text) : undefined) as T;
  }
  return (await res.json()) as T;
}

const json = (method: string, body?: unknown): RequestInit => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: body === undefined ? undefined : JSON.stringify(body),
});

export const api = {
  uploadPitchPdf(file: File): Promise<Pitch> {
    const form = new FormData();
    form.append('file', file);
    return req<Pitch>('/api/pitches', { method: 'POST', body: form });
  },
  createPitch: (p: Pitch) => req<Pitch>('/api/pitches', json('POST', p)),
  updatePitch: (id: number, p: Pitch) => req<Pitch>(`/api/pitches/${id}`, json('PUT', p)),
  getPitch: (id: number) => req<Pitch>(`/api/pitches/${id}`),
  reply: (id: number, message: string) => req<TurnEvent>(`/api/pitches/${id}/reply`, json('POST', { message })),
  nextTurn: (id: number) => req<void>(`/api/pitches/${id}/next-turn`, json('POST')),
  vote: (id: number, choice: 'INVEST' | 'PASS', voterId: string) =>
    req<VoteTally>(`/api/pitches/${id}/vote`, json('POST', { choice, voterId })),
  endPitch: (id: number) => req<void>(`/api/pitches/${id}/end`, json('POST')),
  listOffers: (id: number) => req<Offer[]>(`/api/pitches/${id}/offers`),
  counter: (offerId: number, body: CounterRequest) => req<Offer>(`/api/offers/${offerId}/counter`, json('POST', body)),
  accept: (offerId: number) => req<Offer>(`/api/offers/${offerId}/accept`, json('POST')),
  scorecard: (id: number) => req<Scorecard>(`/api/pitches/${id}/scorecard`),
};

export interface StreamHandlers {
  onOpen?: () => void;
  onError?: () => void;
  onSnapshot?: (s: StageSnapshot) => void;
  onTurn?: (t: TurnEvent) => void;
  onOffer?: (o: Offer) => void;
  onStatus?: (s: StatusEvent) => void;
  onVote?: (v: VoteTally) => void;
  onEnd?: () => void;
}

/** Opens the SSE stream. Returns a function that closes it. */
export function openStream(pitchId: number, h: StreamHandlers): () => void {
  const es = new EventSource(`${BASE}/api/pitches/${pitchId}/stream`);
  const listen = (name: string, fn?: (data: any) => void) => {
    if (!fn) return;
    es.addEventListener(name, (e) => {
      try {
        fn(JSON.parse((e as MessageEvent).data));
      } catch {
        /* ignore malformed event */
      }
    });
  };
  es.onopen = () => h.onOpen?.();
  es.onerror = () => h.onError?.();
  listen('snapshot', h.onSnapshot);
  listen('turn', h.onTurn);
  listen('offer', h.onOffer);
  listen('status', h.onStatus);
  listen('vote', h.onVote);
  listen('end', () => h.onEnd?.());
  return () => es.close();
}
