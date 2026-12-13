export type RoundStatus = "PLANNED" | "ACTIVE" | "COMPLETED";

export interface HackathonRound {
  id: string;
  hackathonId: string;
  name: string;
  description: string | null;
  roundNumber: number;
  startDate: string | null;
  endDate: string | null;
  submissionDeadline: string | null;
  qualificationRequired: boolean;
  status: RoundStatus;
  createdAt: string;
  updatedAt: string;
}
