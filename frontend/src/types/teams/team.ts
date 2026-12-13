export type TeamMemberRole = "LEADER" | "MEMBER";

export type InvitationStatus =
  | "PENDING"
  | "ACCEPTED"
  | "REJECTED"
  | "CANCELLED"
  | "EXPIRED";

export interface Team {
  id: string;
  hackathonId: string;
  teamName: string;
  leaderStudentId: string;
  createdAt: string;
  updatedAt: string;
}

export interface TeamMember {
  id: string;
  teamId: string;
  hackathonId: string;
  studentId: string;
  memberRole: TeamMemberRole;
  joinedAt: string;
}

export interface TeamInvitation {
  id: string;
  teamId: string;
  hackathonId: string;
  invitedStudentId: string;
  invitedByStudentId: string;
  status: InvitationStatus;
  message: string | null;
  expiresAt: string | null;
  respondedAt: string | null;
  createdAt: string;
}

export interface CreateTeamRequest {
  teamName: string;
  leaderStudentId: string;
}

export interface SendInvitationRequest {
  inviterStudentId: string;
  invitedStudentId: string;
  message?: string;
}
