import api from "./api";
import type { JuryAssignment } from "../types/member4";

export interface JuryMember {
  id: string;
  fullName: string;
  email: string;
  phoneNumber: string | null;
  registeredAt: string;
}

export interface JuryRegistrationRequest {
  fullName: string;
  email: string;
  phoneNumber?: string;
}

interface ApiResult<T> {
  success: boolean;
  message: string;
  data: T;
}

export const registerJuryMember = async (
  request: JuryRegistrationRequest,
): Promise<JuryMember> => {
  const response = await api.post<ApiResult<JuryMember>>(
    "/organizer/jury-members",
    request,
  );

  return response.data.data;
};

export const getOrganizerJuryMembers = async (): Promise<JuryMember[]> => {
  const response = await api.get<ApiResult<JuryMember[]>>(
    "/organizer/jury-members",
  );

  return response.data.data;
};

export const getOrganizerJuryAssignments = async (): Promise<
  JuryAssignment[]
> => {
  const response = await api.get<ApiResult<JuryAssignment[]>>(
    "/organizer/jury-assignments",
  );

  return response.data.data;
};
