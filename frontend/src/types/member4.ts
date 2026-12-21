
export interface AttendanceCheckpoint {
  id: string;
  hackathonId: string;
  checkpointName: string;
  checkpointType: string;
  activeFrom: string | null;
  activeUntil: string | null;
  status: string;
}

export interface AttendanceRecord {
  id: string;
  ticketId: string;
  checkpointId: string;
  attendanceType: string;
  scannedAt: string;
  verificationStatus: string;
  verifiedBy: string | null;
}

export interface CreateCheckpointRequest {
  hackathonId: string;
  checkpointName: string;
  checkpointType: string;
  activeFrom?: string | null;
  activeUntil?: string | null;
}

export interface JuryAssignment {
  id: string;
  hackathonId: string;
  roundId: string;
  juryUserId: string;
  teamId: string | null;
  assignmentStatus: string;
}

export interface EvaluationFramework {
  id: string;
  hackathonId: string;
  roundId: string;
  frameworkName: string;
  evaluationMethod: string;
  aggregationMethod: string;
  status: string;
  version: number;
}

export interface EvaluationCriterion {
  id: string;
  frameworkId: string;
  criterionName: string;
  description: string | null;
  maxMarks: number;
  weightPercentage: number;
  displayOrder: number | null;
}

export interface Evaluation {
  id: string;
  juryAssignmentId: string;
  submissionId: string;
  frameworkId: string;
  totalScore: number | null;
  feedback: string | null;
  evaluationStatus: string;
  submittedAt: string | null;
}

export interface EvaluationScore {
  id?: string;
  evaluationId?: string;
  criterionId: string;
  score: number;
  comments?: string | null;
}

export interface EvaluationAggregationResponse {
  submissionId: string;
  frameworkId: string;
  aggregationMethod: string;
  evaluationCount: number;
  aggregatedScore: number;
}

export interface SubmitEvaluationRequest {
  juryAssignmentId: string;
  submissionId: string;
  frameworkId: string;
  feedback?: string;
  scores: EvaluationScore[];
}

export interface HackathonResult {
  id: string;
  hackathonId: string;
  teamId: string;
  roundId: string;
  finalRank: number | null;
  finalScore: number | null;
  qualificationStatus: string;
  publishedAt: string | null;
}

export interface Award {
  id: string;
  hackathonId: string;
  teamId: string;
  awardName: string;
  awardDescription: string | null;
}
