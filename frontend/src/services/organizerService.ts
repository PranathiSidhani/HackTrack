import axios from "axios";
import api from "./api";

export type OrganizerApplicationStatus =
  | "PENDING_COLLEGE"
  | "COLLEGE_REJECTED"
  | "PENDING_ADMIN"
  | "ADMIN_REJECTED"
  | "APPROVED";

export type OrganizerDecisionOutcome = "APPROVE" | "REJECT";

export interface OrganizerApplicationRequest {
  fullName: string;
  email: string;
  password: string;
  phoneNumber: string;
  collegeId: string;
  designation: string;
  reason: string;
}

export interface OrganizerApplication {
  id: string;
  fullName: string;
  email: string;
  collegeName: string;
  designation: string;
  reason: string;
  status: OrganizerApplicationStatus;
  createdAt: string;
  collegeDecidedAt: string | null;
  collegeDecisionReason: string | null;
  adminDecidedAt: string | null;
  adminDecisionReason: string | null;
}

export interface OrganizerDecision {
  outcome: OrganizerDecisionOutcome;
  reason: string;
}

interface ApiResult<T> {
  success: boolean;
  message: string;
  data: T;
}

const publicApi = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api/v1",
  timeout: 15000,
  allowAbsoluteUrls: false,
});

export async function submitOrganizerApplication(
  fields: OrganizerApplicationRequest,
): Promise<OrganizerApplication> {
  const response = await publicApi.post<ApiResult<OrganizerApplication>>(
    "/organizer-applications",
    fields,
  );

  return response.data.data;
}

export async function checkOrganizerApplicationStatus(
  email: string,
  password: string,
): Promise<OrganizerApplication> {
  const response = await publicApi.post<ApiResult<OrganizerApplication>>(
    "/organizer-applications/status",
    { email, password },
  );

  return response.data.data;
}

export async function getCollegePendingOrganizerApplications(): Promise<
  OrganizerApplication[]
> {
  const response = await api.get<ApiResult<OrganizerApplication[]>>(
    "/organizer-applications/college/pending",
  );

  return response.data.data;
}

export async function submitCollegeOrganizerDecision(
  applicationId: string,
  decision: OrganizerDecision,
): Promise<OrganizerApplication> {
  const response = await api.patch<ApiResult<OrganizerApplication>>(
    `/organizer-applications/${applicationId}/college-decision`,
    decision,
  );

  return response.data.data;
}

export async function getAdminPendingOrganizerApplications(): Promise<
  OrganizerApplication[]
> {
  const response = await api.get<ApiResult<OrganizerApplication[]>>(
    "/admin/organizer-applications",
  );

  return response.data.data;
}

export async function submitAdminOrganizerDecision(
  applicationId: string,
  decision: OrganizerDecision,
): Promise<OrganizerApplication> {
  const response = await api.patch<ApiResult<OrganizerApplication>>(
    `/admin/organizer-applications/${applicationId}/decision`,
    decision,
  );

  return response.data.data;
}
