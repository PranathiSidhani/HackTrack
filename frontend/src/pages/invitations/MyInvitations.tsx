import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Mail, Check, X, RefreshCw } from "lucide-react";

import {
  getStudentInvitations,
  acceptInvitation,
  rejectInvitation,
} from "../../services/invitationService";

import { getTeamById } from "../../services/teamService";
import { getHackathonById } from "../../services/hackathonService";

import type { TeamInvitation } from "../../types/teams/team";

import "./MyInvitations.css";

interface MyInvitationsProps {
  studentId?: string;
}

function InvitationCard({
  invitation,
  isUpdating,
  onAccept,
  onReject,
}: {
  invitation: TeamInvitation;
  isUpdating: boolean;
  onAccept: (id: string) => void;
  onReject: (id: string) => void;
}) {
  const { data: team } = useQuery({
    queryKey: ["invitation-team", invitation.teamId],
    queryFn: () => getTeamById(invitation.teamId),
  });

  const { data: hackathon } = useQuery({
    queryKey: ["invitation-hackathon", invitation.hackathonId],
    queryFn: () => getHackathonById(invitation.hackathonId),
  });

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });

  const getStatusClass = (status: TeamInvitation["status"]) =>
    `invitation-status invitation-status-${status.toLowerCase()}`;

  return (
    <article className="invitation-card">
      <div className="invitation-card-top">
        <div className="invitation-icon">
          <Mail size={21} />
        </div>

        <span className={getStatusClass(invitation.status)}>
          {invitation.status.replace("_", " ")}
        </span>
      </div>

      <h3>{team?.teamName || "Team Invitation"}</h3>

      <p>
        <strong>Hackathon:</strong> {hackathon?.title || "Loading hackathon..."}
      </p>

      <p>
        <strong>Invited by:</strong> {invitation.invitedByStudentId}
      </p>

      {invitation.message && (
        <p className="invitation-message-text">{invitation.message}</p>
      )}

      <p className="invitation-date">
        Received: {formatDate(invitation.createdAt)}
      </p>

      {invitation.expiresAt && invitation.status === "PENDING" && (
        <p className="invitation-date">
          Expires: {formatDate(invitation.expiresAt)}
        </p>
      )}

      {invitation.status === "PENDING" && (
        <div className="invitation-actions">
          <button
            className="invitation-accept"
            disabled={isUpdating}
            onClick={() => onAccept(invitation.id)}
          >
            <Check size={16} />
            Accept
          </button>

          <button
            className="invitation-reject"
            disabled={isUpdating}
            onClick={() => onReject(invitation.id)}
          >
            <X size={16} />
            Reject
          </button>
        </div>
      )}
    </article>
  );
}

function MyInvitations({ studentId }: MyInvitationsProps) {
  const queryClient = useQueryClient();

  const {
    data: invitations = [],
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["student-invitations", studentId],
    queryFn: () => getStudentInvitations(studentId!),
    enabled: Boolean(studentId),
  });

  const acceptMutation = useMutation({
    mutationFn: (invitationId: string) =>
      acceptInvitation(invitationId, studentId!),
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["student-invitations", studentId],
      });
      queryClient.invalidateQueries({
        queryKey: ["student-teams", studentId],
      });
    },
  });

  const rejectMutation = useMutation({
    mutationFn: (invitationId: string) =>
      rejectInvitation(invitationId, studentId!),
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["student-invitations", studentId],
      });
    },
  });

  const isUpdating = acceptMutation.isPending || rejectMutation.isPending;

  return (
    <section className="invitations-page">
      <div className="invitations-heading">
        <div>
          <span className="invitations-eyebrow">TEAM COLLABORATION</span>
          <h1>Team Invitations</h1>
          <p>View and respond to invitations from other teams.</p>
        </div>
      </div>

      {!studentId ? (
        <div className="invitations-message">
          <Mail size={30} />
          <h3>Student profile not connected</h3>
          <p>
            Your invitations will appear here once your account is connected.
          </p>
        </div>
      ) : isLoading ? (
        <div className="invitations-message">
          <p>Loading invitations...</p>
        </div>
      ) : isError ? (
        <div className="invitations-message">
          <p>Unable to load your invitations.</p>
          <button onClick={() => refetch()}>
            <RefreshCw size={16} />
            Try Again
          </button>
        </div>
      ) : invitations.length === 0 ? (
        <div className="invitations-message">
          <Mail size={30} />
          <h3>No invitations yet</h3>
          <p>Team invitations you receive will appear here.</p>
        </div>
      ) : (
        <div className="invitations-list">
          {invitations.map((invitation) => (
            <InvitationCard
              key={invitation.id}
              invitation={invitation}
              isUpdating={isUpdating}
              onAccept={(id) => acceptMutation.mutate(id)}
              onReject={(id) => rejectMutation.mutate(id)}
            />
          ))}
        </div>
      )}

      {(acceptMutation.isError || rejectMutation.isError) && (
        <p className="invitation-error">
          Unable to update the invitation. Please try again.
        </p>
      )}
    </section>
  );
}

export default MyInvitations;
