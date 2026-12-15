import api from "./api";

import type {
  Registration,
  CreateRegistrationRequest,
} from "../types/registrations/registration";

export const registerTeam = async (
  hackathonId: string,
  request: CreateRegistrationRequest,
): Promise<Registration> => {
  const response = await api.post<Registration>(
    `/hackathons/${hackathonId}/registrations`,
    request,
  );

  return response.data;
};

export const getHackathonRegistrations = async (
  hackathonId: string,
): Promise<Registration[]> => {
  const response = await api.get<Registration[]>(
    `/hackathons/${hackathonId}/registrations`,
  );

  return response.data;
};

export const getStudentRegistrations = async (
  studentId: string,
): Promise<Registration[]> => {
  const response = await api.get<Registration[]>(
    `/students/${studentId}/registrations`,
  );

  return response.data;
};

export const getTeamRegistrations = async (
  teamId: string,
): Promise<Registration[]> => {
  const response = await api.get<Registration[]>(
    `/teams/${teamId}/registrations`,
  );

  return response.data;
};
