import api from "./api";
import type { Contact } from "./management";

export const roles = ["STUDENT", "ORGANIZER", "JURY", "COLLEGE_REPRESENTATIVE", "ADMIN"] as const;
export type Role = typeof roles[number];
export type Verification = "PENDING" | "VERIFIED" | "REJECTED";

export interface Account {
  id: string;
  fullName: string;
  email: string;
  active: boolean;
  roles: Role[];
  student: boolean;
  eligibleRepresentative: boolean;
}

export interface CollegeRow {
  id: string;
  name: string;
  city: string | null;
  email: string | null;
  createdAt: string;
  verificationStatus: Verification;
  pendingRepresentatives: number;
}

interface Applicant {
  id: string;
  userId: string;
  fullName: string;
  email: string;
  active: boolean;
  designation: string;
  createdAt: string;
  verificationStatus: Verification;
}

interface DecisionEvent {
  administrator: string;
  administratorId: string;
  targetType: string;
  targetId: string;
  action: string;
  newValue: string;
  reason: string;
  recordedAt: string;
}

export interface Details extends Pick<CollegeRow, "id" | "name" | "verificationStatus" | "createdAt"> {
  contact: Contact;
  representatives: Applicant[];
  history: DecisionEvent[];
}

interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
}

export async function directory<T>(type: "users" | "colleges", params: URLSearchParams) {
  const response = await api.get<{ data: Page<T> }>("/admin/" + type, { params });
  return response.data.data;
}

export async function collegeDetails(id: string) {
  return (await api.get<{ data: Details }>("/admin/colleges/" + id)).data.data;
}

export interface Change {
  title: string;
  description: string;
  path: string;
  body: Record<string, unknown>;
  destructive?: boolean;
  edit?: boolean;
}

export async function applyChange(change: Change, reason: string) {
  const body = { ...change.body, reason };
  if (change.edit) await api.put(change.path, body);
  else await api.patch(change.path, body);
}
