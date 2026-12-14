import api from "./api";

import type { HackathonRound } from "../types/rounds/round";

export const getHackathonRounds = async (
  hackathonId: string,
): Promise<HackathonRound[]> => {
  const response = await api.get<HackathonRound[]>(
    `/hackathons/${hackathonId}/rounds`,
  );

  return response.data;
};
