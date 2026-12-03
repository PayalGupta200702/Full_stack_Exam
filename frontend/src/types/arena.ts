export type DemoRole = 'Founder' | 'Host' | 'Audience' | 'Admin';

export type InvestorStatus = 'Listening' | 'Questioning' | 'Offer Made' | 'Out';

export interface PitchSetupData {
  companyName: string;
  askAmount: number;
  equityOffered: number;
  annualRevenue: number;
  summary: string;
}

export interface InvestorPersona {
  id: string;
  name: string;
  archetype: string;
  status: InvestorStatus;
}

export interface StageMessage {
  id: string;
  senderName: string;
  senderRole: string;
  content: string;
  timestamp: string;
}