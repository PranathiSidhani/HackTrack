export type RegistrationStatus =
  | "PENDING_PAYMENT"
  | "PENDING"
  | "CONFIRMED"
  | "REJECTED"
  | "CANCELLED"
  | "WITHDRAWN";

export interface Registration {
  id: string;
  hackathonId: string;
  teamId: string;
  submittedByStudentId: string;
  status: RegistrationStatus;
  registeredAt: string;
  updatedAt: string;
}

export interface CreateRegistrationRequest {
  teamId: string;
  studentId: string;
}
