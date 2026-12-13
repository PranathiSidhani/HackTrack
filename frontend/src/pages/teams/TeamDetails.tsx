import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useParams, useNavigate } from "react-router-dom";
import {
  Users,
  ArrowLeft,
  Crown,
  UserRound,
  RefreshCw,
  Mail,
  Send,
} from "lucide-react";

import { getTeamById, getTeamMembers } from "../../services/teamService";
import {
  getTeamInvitations,
  sendTeamInvitation,
} from "../../services/invitationService";
import { getHackathonById } from "../../services/hackathonService";

import "./TeamDetails.css";

function TeamDetails() {
  const { teamId } = useParams<{ teamId: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [invitedStudentId, setInvitedStudentId] = useState("");
  const [invitationMessage, setInvitationMessage] = useState("");
  const [feedback, setFeedback] = useState("");
  const [feedbackType, setFeedbackType] = useState<"success" | "error" | "">(
    "",
  );

  const {
    data: team,
    isLoading: teamLoading,
    isError: teamError,
    refetch: refetchTeam,
  } = useQuery({
    queryKey: ["team-details", teamId],
    queryFn: () => getTeamById(teamId!),
    enabled: Boolean(teamId),
  });

  const { data: members = [], isLoading: membersLoading } = useQuery({
    queryKey: ["team-members", teamId],
    queryFn: () => getTeamMembers(teamId!),
    enabled: Boolean(teamId),
  });

  const { data: invitations = [], isLoading: invitationsLoading } = useQuery({
    queryKey: ["team-invitations", teamId],
    queryFn: () => getTeamInvitations(teamId!),
    enabled: Boolean(teamId),
  });

  const { data: hackathon } = useQuery({
    queryKey: ["hackathon-details", team?.hackathonId],
    queryFn: () => getHackathonById(team!.hackathonId),
    enabled: Boolean(team?.hackathonId),
  });

  const sendInvitationMutation = useMutation({
    mutationFn: () =>
      sendTeamInvitation(teamId!, {
        inviterStudentId: team!.leaderStudentId,
        invitedStudentId: invitedStudentId.trim(),
        message: invitationMessage.trim() || undefined,
      }),

    onSuccess: async () => {
      setFeedback("Invitation sent successfully!");
      setFeedbackType("success");

      setInvitedStudentId("");
      setInvitationMessage("");

      await queryClient.invalidateQueries({
        queryKey: ["team-invitations", teamId],
      });
    },

    onError: (error: unknown) => {
      console.error("Invitation failed:", error);

      const errorMessage =
        error instanceof Error
          ? error.message
          : "Unable to send invitation. Please try again.";

      setFeedback(errorMessage);
      setFeedbackType("error");
    },
  });

  const handleSendInvitation = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    setFeedback("");
    setFeedbackType("");

    if (!invitedStudentId.trim()) {
      setFeedback("Please enter the student's ID.");
      setFeedbackType("error");
      return;
    }

    if (invitedStudentId.trim() === team?.leaderStudentId) {
      setFeedback("You cannot invite yourself.");
      setFeedbackType("error");
      return;
    }

    sendInvitationMutation.mutate();
  };

  if (teamLoading) {
    return (
      <div className="team-details-message">
        <p>Loading team details...</p>
      </div>
    );
  }

  if (teamError || !team) {
    return (
      <div className="team-details-message">
        <Users size={30} />
        <h3>Unable to load team details</h3>

        <button onClick={() => refetchTeam()}>
          <RefreshCw size={16} />
          Try Again
        </button>
      </div>
    );
  }

  const getInvitationStatusClass = (status: string) =>
    `team-invitation-status team-invitation-${status.toLowerCase()}`;

  const isTeamLeader = members.some(
    (member) =>
      member.studentId === team.leaderStudentId &&
      member.memberRole === "LEADER",
  );

  const pendingInvitations = invitations.filter(
    (invitation) => invitation.status === "PENDING",
  );

  const teamFull =
    hackathon?.maxTeamSize !== undefined &&
    members.length + pendingInvitations.length >= hackathon.maxTeamSize;

  return (
    <section className="team-details-page">
      <button
        className="team-details-back"
        onClick={() => navigate("/student/teams")}
      >
        <ArrowLeft size={17} />
        Back to My Teams
      </button>

      <div className="team-details-heading">
        <div className="team-details-icon">
          <Users size={28} />
        </div>

        <div>
          <span className="team-details-eyebrow">TEAM MANAGEMENT</span>
          <h1>{team.teamName}</h1>
          <p>{hackathon?.title || "Loading hackathon information..."}</p>
        </div>
      </div>

      <button
        type="button"
        className="team-submit-project-button"
        onClick={() =>
          navigate(`/hackathons/${team.hackathonId}/teams/${team.id}/submit`)
        }
      >
        <Send size={17} />
        Submit Project
      </button>

      <div className="team-details-info-grid">
        <article className="team-details-info-card">
          <span>Team Members</span>
          <strong>{membersLoading ? "..." : members.length}</strong>
        </article>

        <article className="team-details-info-card">
          <span>Maximum Team Size</span>
          <strong>{hackathon?.maxTeamSize ?? "—"}</strong>
        </article>

        <article className="team-details-info-card">
          <span>Hackathon Mode</span>
          <strong>{hackathon?.mode ?? "—"}</strong>
        </article>
      </div>

      <div className="team-details-section">
        <div className="team-details-section-heading">
          <div>
            <h2>Team Members</h2>
            <p>Students currently belonging to this team.</p>
          </div>

          <span>{members.length} members</span>
        </div>

        {membersLoading ? (
          <p className="team-details-muted">Loading members...</p>
        ) : members.length === 0 ? (
          <p className="team-details-muted">No team members found.</p>
        ) : (
          <div className="team-members-list">
            {members.map((member) => (
              <article className="team-member-card" key={member.id}>
                <div className="team-member-avatar">
                  <UserRound size={20} />
                </div>

                <div className="team-member-info">
                  <strong>{member.studentId}</strong>
                  <span>
                    {member.memberRole === "LEADER"
                      ? "Team Leader"
                      : "Team Member"}
                  </span>
                </div>

                {member.memberRole === "LEADER" ? (
                  <span className="team-leader-badge">
                    <Crown size={14} />
                    Leader
                  </span>
                ) : (
                  <span className="team-member-badge">Member</span>
                )}
              </article>
            ))}
          </div>
        )}
      </div>

      {isTeamLeader && (
        <div className="team-details-section">
          <div className="team-details-section-heading">
            <div>
              <h2>Invite Students</h2>
              <p>Invite another student to join your team.</p>
            </div>
          </div>

          {teamFull ? (
            <div className="team-details-empty">
              <Users size={25} />
              <p>
                Your team has reached its maximum available capacity, including
                pending invitations.
              </p>
            </div>
          ) : (
            <form className="team-invite-form" onSubmit={handleSendInvitation}>
              <div className="team-form-field">
                <label htmlFor="invited-student-id">Student ID (UUID)</label>

                <input
                  id="invited-student-id"
                  type="text"
                  placeholder="Enter the student's UUID"
                  value={invitedStudentId}
                  onChange={(event) => setInvitedStudentId(event.target.value)}
                  required
                />
              </div>

              <div className="team-form-field">
                <label htmlFor="invitation-message">
                  Invitation Message (Optional)
                </label>

                <textarea
                  id="invitation-message"
                  placeholder="Write a short invitation message..."
                  value={invitationMessage}
                  onChange={(event) => setInvitationMessage(event.target.value)}
                  maxLength={500}
                  rows={3}
                />
              </div>

              {feedback && (
                <div
                  className={`team-feedback team-feedback-${feedbackType}`}
                  role="status"
                >
                  {feedback}
                </div>
              )}

              <button
                type="submit"
                className="team-invite-submit"
                disabled={sendInvitationMutation.isPending}
              >
                <Send size={17} />

                {sendInvitationMutation.isPending
                  ? "Sending Invitation..."
                  : "Send Invitation"}
              </button>
            </form>
          )}
        </div>
      )}

      <div className="team-details-section">
        <div className="team-details-section-heading">
          <div>
            <h2>Team Invitations</h2>
            <p>Track invitations sent to prospective members.</p>
          </div>
        </div>

        {invitationsLoading ? (
          <p className="team-details-muted">Loading invitations...</p>
        ) : invitations.length === 0 ? (
          <div className="team-details-empty">
            <Mail size={25} />
            <p>No invitations have been sent yet.</p>
          </div>
        ) : (
          <div className="team-invitations-list">
            {invitations.map((invitation) => (
              <article className="team-invitation-card" key={invitation.id}>
                <div>
                  <strong>{invitation.invitedStudentId}</strong>

                  <p>
                    Sent:{" "}
                    {new Date(invitation.createdAt).toLocaleDateString("en-IN")}
                  </p>
                </div>

                <span className={getInvitationStatusClass(invitation.status)}>
                  {invitation.status.replace("_", " ")}
                </span>
              </article>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}

export default TeamDetails;
