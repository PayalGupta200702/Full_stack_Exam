// Helpers used only by components/deal/* (keeps zero overlap with Member 2A).
import type { OfferDTO, ScorecardDTO } from "../../types/arena";

export const API_BASE: string =
  (import.meta as any).env?.VITE_API_BASE ?? "http://localhost:8080";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...init,
  });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      message = body.message ?? body.error ?? message;
    } catch {
      /* ignore non-JSON error bodies */
    }
    throw new Error(message);
  }
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export interface CounterPayload {
  offerAmount: number;
  equityPercent: number;
  royaltyMultiple?: number;
}

export const dealApi = {
  counter: (offerId: number | string, body: CounterPayload) =>
    request<OfferDTO>(`/api/offers/${offerId}/counter`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  accept: (offerId: number | string) =>
    request<OfferDTO>(`/api/offers/${offerId}/accept`, { method: "POST" }),
  vote: (pitchId: number | string, vote: "INVEST" | "PASS") =>
    request<void>(`/api/pitches/${pitchId}/vote`, {
      method: "POST",
      body: JSON.stringify({ vote }),
    }),
  nextTurn: (pitchId: number | string) =>
    request<void>(`/api/pitches/${pitchId}/next-turn`, { method: "POST" }),
  endPitch: (pitchId: number | string) =>
    request<void>(`/api/pitches/${pitchId}/end`, { method: "POST" }),
  scorecard: (pitchId: number | string) =>
    request<ScorecardDTO>(`/api/pitches/${pitchId}/scorecard`),
};

// ---------- client-side preview math (display only; server is source of truth) ----------

export function round2(n: number): number {
  return Math.round((n + Number.EPSILON) * 100) / 100;
}

export interface DealPreview {
  impliedValuation: number | null;
  founderRetainedPercent: number | null;
  royaltyTotal: number | null;
}

export function previewDeal(
  amount: number,
  equityPercent: number,
  royaltyMultiple?: number
): DealPreview {
  const validEquity = equityPercent >= 0.1 && equityPercent <= 100;
  const validAmount = amount > 0;
  return {
    impliedValuation:
      validEquity && validAmount ? round2(amount / (equityPercent / 100)) : null,
    founderRetainedPercent: validEquity ? round2(100 - equityPercent) : null,
    royaltyTotal:
      validAmount && royaltyMultiple && royaltyMultiple > 0
        ? round2(amount * royaltyMultiple)
        : null,
  };
}

export const money = (n: number | null | undefined): string =>
  n == null
    ? "—"
    : new Intl.NumberFormat("en-US", {
        style: "currency",
        currency: "USD",
        maximumFractionDigits: 0,
      }).format(n);

export const pct = (n: number | null | undefined): string =>
  n == null ? "—" : `${n.toFixed(2)}%`;

export function formatCountdown(msLeft: number): string {
  if (msLeft <= 0) return "Expired";
  const s = Math.floor(msLeft / 1000);
  const m = Math.floor(s / 60);
  return `${String(m).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
}
