export type HackathonMode = "ONLINE" | "OFFLINE" | "HYBRID";

export type HackathonStatus = "DRAFT" | "PUBLISHED" | "CANCELLED" | "COMPLETED";

export type RegistrationStatus = "NOT_STARTED" | "OPEN" | "CLOSED";

export type EventStatus = "UPCOMING" | "ONGOING" | "COMPLETED";

export interface Hackathon {
  id: string;
  createdBy: string;
  title: string;
  description: string;
  domain: string;
  mode: HackathonMode;
  venue: string | null;
  city: string | null;
  state: string | null;
  country: string | null;
  onlineUrl: string | null;
  startDate: string;
  endDate: string;
  registrationStart: string | null;
  registrationDeadline: string;
  registrationFee: number;
  currency: string;
  minTeamSize: number;
  maxTeamSize: number;
  eligibilityDescription: string | null;
  status: HackathonStatus;
  registrationStatus: RegistrationStatus;
  eventStatus: EventStatus;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface HackathonSearchParams {
  keyword?: string;
  domain?: string;
  mode?: HackathonMode;
  city?: string;
  startDate?: string;
  endDate?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: "asc" | "desc";
}

export interface HackathonPage {
  content: Hackathon[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
