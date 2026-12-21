import api from "./api";

import type {
  Hackathon,
  HackathonPage,
  HackathonSearchParams,
} from "../types/hackathons/hackathon";

export const searchHackathons = async (
  params: HackathonSearchParams,
): Promise<HackathonPage> => {
  const response = await api.get<HackathonPage>("/hackathons/search", {
    params,
  });

  return response.data;
};

export const getHackathonById = async (id: string): Promise<Hackathon> => {
  const response = await api.get<Hackathon>(`/hackathons/${id}`);

  return response.data;
};

export const getPublishedHackathons = async (): Promise<Hackathon[]> => {
  const response = await api.get<Hackathon[]>("/hackathons");

  return response.data;
};

export const getOrganizerHackathons = async (): Promise<Hackathon[]> => {
  const response = await api.get<Hackathon[]>("/hackathons/organizer");

  return response.data;
};

export const createHackathon = async (
  data: HackathonRequest,
): Promise<Hackathon> => {
  const response = await api.post<Hackathon>("/hackathons", data);

  return response.data;
};

export const updateHackathon = async (
  id: string,
  data: HackathonRequest,
): Promise<Hackathon> => {
  const response = await api.put<Hackathon>(`/hackathons/${id}`, data);

  return response.data;
};

export const publishHackathon = async (id: string): Promise<Hackathon> => {
  const response = await api.patch<Hackathon>(`/hackathons/${id}/publish`);

  return response.data;
};

export const cancelHackathon = async (id: string): Promise<Hackathon> => {
  const response = await api.patch<Hackathon>(`/hackathons/${id}/cancel`);

  return response.data;
};

export interface HackathonRequest {
  title: string;
  description: string;
  domain: string;
  mode: "ONLINE" | "OFFLINE" | "HYBRID";
  venue?: string | null;
  city?: string | null;
  state?: string | null;
  country?: string | null;
  onlineUrl?: string | null;
  startDate: string;
  endDate: string;
  registrationStart?: string | null;
  registrationDeadline: string;
  registrationFee: number;
  currency?: string;
  minTeamSize: number;
  maxTeamSize: number;
  eligibilityDescription?: string | null;
}
