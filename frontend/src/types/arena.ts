// Mirrors backend com.arena.common.dto. BigDecimal values arrive as JSON numbers.

export type Role = 'FOUNDER' | 'HOST' | 'AUDIENCE' | 'ADMIN';
export type InvestorStatus = 'Listening' | 'Questioning' | 'Offer Made' | 'Out';
export type OfferStatus = 'PENDING' | 'COUNTERED' | 'ACCEPTED' | 'EXPIRED' | 'WITHDRAWN';
export type TurnType = 'QUESTION' | 'FOUNDER_REPLY' | 'OFFER' | 'OUT';
export type AiAction = 'ASK_QUESTION' | 'MAKE_OFFER' | 'GO_OUT';
export type Outcome = 'DEAL_CLOSED' | 'OPEN_OFFERS' | 'NO_DEAL';

export interface Pitch {
  id: number | null;
  companyName: string;
  askAmount: number;
  equityOffered: number;
  annualRevenue: number;
  summary: string;
}

export interface RoyaltyScenario {
  revenueSharePercent: number;
  annualDeduction: number;
  yearsToRepay: number | null;
}

export interface Offer {
  id: number;
  pitchId: number;
  investorId: string;
  investorName: string;
  amount: number;
  equityPercent: number;
  royaltyMultiple: number | null;
  status: OfferStatus;
  expiresAt: string;
  impliedValuation: number;
  preMoneyValuation: number;
  founderRetainedPercent: number;
  royaltyTotal: number;
  royaltyScenarios: RoyaltyScenario[];
  originalAmount: number;
  originalEquityPercent: number;
  originalRoyaltyMultiple: number | null;
  counterCount: number;
}

export interface TurnEvent {
  pitchId: number;
  seq: number;
  type: TurnType;
  speakerId: string;
  speakerName: string;
  archetype: string;
  publicDialogue: string;
  action: AiAction | null;
  offer: Offer | null;
  timestamp: string;
}

export interface VoteTally {
  invest: number;
  pass: number;
  investPercent: number;
}

export interface StatusEvent {
  speakerId: string | null;
  statuses: Record<string, InvestorStatus>;
}

export interface StageSnapshot {
  pitch: Pitch;
  turns: TurnEvent[];
  offers: Offer[];
  statuses: Record<string, InvestorStatus>;
  votes: VoteTally;
  ended: boolean;
}

export interface InvestorFeedback {
  investorId: string;
  investorName: string;
  archetype: string;
  finalAction: string;
  privateAssessment: string;
  allNotes: string[];
}

export interface Scorecard {
  pitchId: number;
  companyName: string;
  status: string;
  outcome: Outcome;
  investorFeedback: InvestorFeedback[];
  dealHistory: Offer[];
  audienceInvest: number;
  audiencePass: number;
  audienceSentimentScore: number;
  generatedAt: string;
}

export interface CounterRequest {
  amount: number;
  equityPercent: number;
  royaltyMultiple: number | null;
}

export interface Persona {
  id: string;
  name: string;
  archetype: string;
  blurb: string;
}

// Same ids as backend PersonaConfig
export const PERSONAS: Persona[] = [
  { id: 'saas-hawk', name: 'Maya Chen', archetype: 'SaaS Metrics Hawk', blurb: 'MRR, churn, CAC, LTV' },
  { id: 'brand-builder', name: 'Jordan Brooks', archetype: 'Consumer Brand Builder', blurb: 'Brand, retention, margins' },
  { id: 'deeptech-vc', name: 'Dr. Arjun Rao', archetype: 'Moonshot DeepTech VC', blurb: 'Moats, IP, 100x upside' },
  { id: 'royalty-shark', name: 'Vince Marlow', archetype: 'Royalty & Cash-Flow Shark', blurb: 'Royalty deals, cash conversion' },
  { id: 'impact-angel', name: 'Amara Okafor', archetype: 'Social Impact Angel', blurb: 'Mission and measurable impact' },
];
