import { isAxiosError } from "axios";
import api, { updateProfile } from "./api";
import type { Profile } from "../types/auth";

export interface Contact {
  email: string;
  phoneNumber: string;
  website: string;
  addressLine1: string;
  addressLine2: string;
  city: string;
  state: string;
  country: string;
  postalCode: string;
}

export interface College extends Contact {
  id: string;
  name: string;
  verificationStatus: string;
  departments: { id: string; name: string; code: string | null }[];
}

export interface ApplicationStatus {
  requestId: string;
  collegeName: string;
  collegeStatus: string;
  representativeStatus: string;
}

export const loadProfile = async () => (await api.get<{data: Profile}>("/users/me")).data.data;
export const loadCollege = async () => (await api.get<{data: College}>("/colleges/me")).data.data;

export function errorMessage(error: unknown) {
  if (isAxiosError(error)) {
    const response = error.response;
    if (response?.status === 401) return "Check your email and password.";
    if (response?.status === 403) return "This account is not authorized for this page.";
    if (response?.status === 409 && response.data?.message === "Registration conflict")
      return "The submitted details conflict with an existing record.";
    const [first] = Object.entries(response?.data?.errors ?? {});
    if (first) return first[0] + " " + first[1];
    if (response?.data?.message) return response.data.message as string;
  }
  return "Could not complete the request. Please try again.";
}

export function fields(form: HTMLFormElement) {
  const values: Record<string, string> = {};
  new FormData(form).forEach((value, key) => {
    values[key] = key === "password" ? String(value) : String(value).trim();
  });
  return values;
}

export function saveStudent(form: HTMLFormElement) {
  const input = fields(form);
  return updateProfile({
    ...input, graduationYear: input.graduationYear ? Number(input.graduationYear) : null,
    departmentId: input.departmentId || null,
  });
}
