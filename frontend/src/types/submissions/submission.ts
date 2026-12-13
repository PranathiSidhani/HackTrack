export type SubmissionStatus =
  | "DRAFT"
  | "SUBMITTED"
  | "UNDER_REVIEW"
  | "ACCEPTED"
  | "REJECTED";

export interface Submission {
  id: string;
  teamId: string;
  hackathonId: string;
  roundId: string;
  submittedByStudentId: string;
  projectTitle: string;
  description: string;
  githubUrl: string | null;
  demoUrl: string | null;
  videoUrl: string | null;
  status: SubmissionStatus;
  submittedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateSubmissionRequest {
  studentId: string;
  projectTitle: string;
  description: string;
  githubUrl?: string;
  demoUrl?: string;
  videoUrl?: string;
}

export interface SubmissionFile {
  id: string;
  submissionId: string;
  uploadedByStudentId: string;
  originalFilename: string;
  storageKey: string;
  contentType: string | null;
  fileSizeBytes: number;
  uploadedAt: string | null;
}
