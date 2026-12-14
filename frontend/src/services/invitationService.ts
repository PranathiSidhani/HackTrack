import api from "./api";

import type {
  TeamInvitation,
  SendInvitationRequest,
} from "../types/teams/team";

export const sendTeamInvitation = async (
  teamId: string,
  request: SendInvitationRequest,
): Promise<TeamInvitation> => {
  const response = await api.post<TeamInvitation>(
    `/teams/${teamId}/invitations`,
    request,
  );

  return response.data;
};

export const getStudentInvitations = async (
  studentId: string,
): Promise<TeamInvitation[]> => {
  const response = await api.get<TeamInvitation[]>(
    `/students/${studentId}/invitations`,
  );

  return response.data;
};

export const getTeamInvitations = async (
  teamId: string,
): Promise<TeamInvitation[]> => {
  const response = await api.get<TeamInvitation[]>(
    `/teams/${teamId}/invitations`,
  );

  return response.data;
};

export const acceptInvitation = async (
  invitationId: string,
  studentId: string,
): Promise<TeamInvitation> => {
  const response = await api.patch<TeamInvitation>(
    `/invitations/${invitationId}/accept`,
    { studentId },
  );

  return response.data;
};

export const rejectInvitation = async (
  invitationId: string,
  studentId: string,
): Promise<TeamInvitation> => {
  const response = await api.patch<TeamInvitation>(
    `/invitations/${invitationId}/reject`,
    { studentId },
  );

  return response.data;
};
