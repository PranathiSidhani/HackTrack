
import api from "./api";

import type {
  AttendanceCheckpoint,
  AttendanceRecord,
  CreateCheckpointRequest,
  JuryAssignment,
  EvaluationFramework,
  EvaluationCriterion,
  Evaluation,
  EvaluationScore,
  EvaluationAggregationResponse,
  HackathonResult,
  Award,
} from "../types/member4";

// ================= ATTENDANCE =================

export const getAttendanceStatus = async () => {
  const response = await api.get<string>("/attendance/status");
  return response.data;
};

export const getHackathonCheckpoints = async (
  hackathonId: string
): Promise<AttendanceCheckpoint[]> => {
  const response = await api.get<AttendanceCheckpoint[]>(
    `/attendance/checkpoints/hackathon/${hackathonId}`
  );
  return response.data;
};

export const getActiveCheckpoints = async (
  hackathonId: string
): Promise<AttendanceCheckpoint[]> => {
  const response = await api.get<AttendanceCheckpoint[]>(
    `/attendance/checkpoints/hackathon/${hackathonId}/active`
  );
  return response.data;
};

export const createCheckpoint = async (
  request: CreateCheckpointRequest
): Promise<AttendanceCheckpoint> => {
  const response = await api.post<AttendanceCheckpoint>(
    "/attendance/checkpoints",
    request
  );
  return response.data;
};

export const getCheckpointAttendance = async (
  checkpointId: string
): Promise<AttendanceRecord[]> => {
  const response = await api.get<AttendanceRecord[]>(
    `/attendance/checkpoint/${checkpointId}/records`
  );
  return response.data;
};

export const getTicketAttendanceHistory = async (
  ticketId: string
): Promise<AttendanceRecord[]> => {
  const response = await api.get<AttendanceRecord[]>(
    `/attendance/ticket/${ticketId}/history`
  );
  return response.data;
};

export const checkOutTicket = async (
  ticketId: string,
  checkpointId: string,
  verifiedBy: string
): Promise<AttendanceRecord> => {
  const response = await api.post<AttendanceRecord>(
    "/attendance/check-out",
    null,
    {
      params: { ticketId, checkpointId, verifiedBy },
    }
  );
  return response.data;
};

// ================= JURY ASSIGNMENTS =================

export const assignJury = async (
  hackathonId: string,
  roundId: string,
  juryUserId: string,
  teamId?: string
): Promise<JuryAssignment> => {
  const response = await api.post<JuryAssignment>(
    "/jury/assignments",
    null,
    {
      params: {
        hackathonId,
        roundId,
        juryUserId,
        ...(teamId ? { teamId } : {}),
      },
    }
  );

  return response.data;
};

export const getMyJuryAssignments = async (
  juryUserId: string
): Promise<JuryAssignment[]> => {
  const response = await api.get<JuryAssignment[]>(
    "/jury/assignments/my",
    {
      params: { juryUserId },
    }
  );

  return response.data;
};

// ================= EVALUATION FRAMEWORKS =================

export const createEvaluationFramework = async (
  framework: Omit<EvaluationFramework, "id" | "status" | "version">
): Promise<EvaluationFramework> => {
  const response = await api.post<EvaluationFramework>(
    "/evaluations/frameworks",
    { ...framework }
  );

  return response.data;
};

export const activateEvaluationFramework = async (
  frameworkId: string
): Promise<EvaluationFramework> => {
  const response = await api.patch<EvaluationFramework>(
    `/evaluations/frameworks/${frameworkId}/activate`
  );

  return response.data;
};

export const getEvaluationFrameworks = async (
  hackathonId: string
): Promise<EvaluationFramework[]> => {
  const response = await api.get<EvaluationFramework[]>(
    `/evaluations/frameworks/hackathon/${hackathonId}`
  );

  return response.data;
};

export const getEvaluationCriteria = async (
  frameworkId: string
): Promise<EvaluationCriterion[]> => {
  const response = await api.get<EvaluationCriterion[]>(
    `/evaluations/frameworks/${frameworkId}/criteria`
  );

  return response.data;
};

export const saveEvaluationCriteria = async (
  frameworkId: string,
  criteria: Omit<EvaluationCriterion, "id" | "frameworkId">[]
): Promise<EvaluationCriterion[]> => {
  const response = await api.post<EvaluationCriterion[]>(
    `/evaluations/frameworks/${frameworkId}/criteria`,
    criteria.map((criterion) => ({
      ...criterion,
      frameworkId,
    }))
  );

  return response.data;
};

// ================= JURY EVALUATION & SCORING =================

export const submitEvaluation = async (
  juryAssignmentId: string,
  submissionId: string,
  frameworkId: string,
  feedback: string,
  scores: Omit<EvaluationScore, "id" | "evaluationId">[]
): Promise<Evaluation> => {
  const response = await api.post<Evaluation>(
    "/evaluations",
    scores,
    {
      params: {
        juryAssignmentId,
        submissionId,
        frameworkId,
        ...(feedback.trim() ? { feedback: feedback.trim() } : {}),
      },
    }
  );

  return response.data;
};

export const getSubmissionEvaluations = async (
  submissionId: string
): Promise<Evaluation[]> => {
  const response = await api.get<Evaluation[]>(
    `/evaluations/submission/${submissionId}`
  );

  return response.data;
};

export const getEvaluationScores = async (
  evaluationId: string
): Promise<EvaluationScore[]> => {
  const response = await api.get<EvaluationScore[]>(
    `/evaluations/${evaluationId}/scores`
  );

  return response.data;
};

export const getEvaluationAggregation = async (
  submissionId: string,
  frameworkId: string
): Promise<EvaluationAggregationResponse> => {
  const response = await api.get<EvaluationAggregationResponse>(
    `/evaluations/submission/${submissionId}/aggregate`,
    {
      params: { frameworkId },
    }
  );

  return response.data;
};

// ================= RESULTS & RANKINGS =================

export const createResult = async (
  result: {
    hackathonId: string;
    teamId: string;
    roundId: string;
    finalScore: number;
  }
): Promise<HackathonResult> => {
  const response = await api.post<HackathonResult>(
    "/results",
    result
  );

  return response.data;
};

export const getHackathonResults = async (
  hackathonId: string
): Promise<HackathonResult[]> => {
  const response = await api.get<HackathonResult[]>(
    `/results/hackathon/${hackathonId}`
  );

  return response.data;
};

export const getRoundRankings = async (
  roundId: string
): Promise<HackathonResult[]> => {
  const response = await api.get<HackathonResult[]>(
    `/results/round/${roundId}/rankings`
  );

  return response.data;
};

export const calculateRankings = async (
  frameworkId: string
): Promise<HackathonResult[]> => {
  const response = await api.post<HackathonResult[]>(
    `/results/calculate/${frameworkId}`
  );

  return response.data;
};

export const approveResult = async (
  resultId: string
): Promise<HackathonResult> => {
  const response = await api.patch<HackathonResult>(
    `/results/${resultId}/approve`
  );

  return response.data;
};

export const publishResult = async (
  resultId: string
): Promise<HackathonResult> => {
  const response = await api.patch<HackathonResult>(
    `/results/${resultId}/publish`
  );

  return response.data;
};

// ================= AWARDS =================

export const createAward = async (
  award: {
    hackathonId: string;
    teamId: string;
    awardName: string;
    awardDescription?: string | null;
  }
): Promise<Award> => {
  const response = await api.post<Award>(
    "/results/awards",
    award
  );

  return response.data;
};

export const getHackathonAwards = async (
  hackathonId: string
): Promise<Award[]> => {
  const response = await api.get<Award[]>(
    `/results/awards/hackathon/${hackathonId}`
  );

  return response.data;
};

// ================= PUBLISHED RESULTS =================

export const getPublishedHackathonResults = async (
  hackathonId: string
): Promise<HackathonResult[]> => {
  const response = await api.get<HackathonResult[]>(
    `/results/published/hackathon/${hackathonId}`
  );

  return response.data;
};

export const getPublishedRoundRankings = async (
  roundId: string
): Promise<HackathonResult[]> => {
  const response = await api.get<HackathonResult[]>(
    `/results/published/round/${roundId}/rankings`
  );

  return response.data;
};

export const getPublishedTeamResults = async (
  teamId: string
): Promise<HackathonResult[]> => {
  const response = await api.get<HackathonResult[]>(
    `/results/published/team/${teamId}`
  );

  return response.data;
};
