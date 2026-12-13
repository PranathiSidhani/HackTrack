import api from "./api";

import type { Team, TeamMember, CreateTeamRequest } from "../types/teams/team";

export const createTeam = async (
  hackathonId: string,
  request: CreateTeamRequest,
): Promise<Team> => {
  const response = await api.post<Team>(
    `/hackathons/${hackathonId}/teams`,
    request,
  );

  return response.data;
};

export const getHackathonTeams = async (
  hackathonId: string,
): Promise<Team[]> => {
  const response = await api.get<Team[]>(`/hackathons/${hackathonId}/teams`);

  return response.data;
};

export const getStudentTeams = async (studentId: string): Promise<Team[]> => {
  const response = await api.get<Team[]>(`/students/${studentId}/teams`);

  return response.data;
};

export const getTeamById = async (teamId: string): Promise<Team> => {
  const response = await api.get<Team>(`/teams/${teamId}`);

  return response.data;
};

export const getTeamMembers = async (teamId: string): Promise<TeamMember[]> => {
  const response = await api.get<TeamMember[]>(`/teams/${teamId}/members`);

  return response.data;
};

export const addTeamMember = async (
  teamId: string,
  studentId: string,
): Promise<TeamMember> => {
  const response = await api.post<TeamMember>(`/teams/${teamId}/members`, {
    studentId,
  });

  return response.data;
};
