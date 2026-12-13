import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Users, RefreshCw, UserRound, Plus, X, ArrowRight } from "lucide-react";

import {
  createTeam,
  getStudentTeams,
  getTeamMembers,
} from "../../services/teamService";
import { getPublishedHackathons } from "../../services/hackathonService";

import "./MyTeams.css";

interface MyTeamsProps {
  studentId?: string;
}

interface TeamCardProps {
  team: {
    id: string;
    hackathonId: string;
    teamName: string;
    leaderStudentId: string;
  };
  hackathonTitle?: string;
}

function TeamCard({ team, hackathonTitle }: TeamCardProps) {
  const navigate = useNavigate();

  const { data: members = [], isLoading } = useQuery({
    queryKey: ["team-members", team.id],
    queryFn: () => getTeamMembers(team.id),
  });

  return (
    <article className="my-team-card">
      <div className="my-team-icon">
        <Users size={22} />
      </div>

      <h3>{team.teamName}</h3>

      <p>
        <span>Hackathon:</span> {hackathonTitle || team.hackathonId}
      </p>

      <p>
        <span>Team Members:</span> {isLoading ? "Loading..." : members.length}
      </p>

      <p>
        <span>Team Leader ID:</span> {team.leaderStudentId}
      </p>

      <p>
        <span>Team ID:</span> {team.id}
      </p>

      <button
        type="button"
        className="view-team-button"
        onClick={() => navigate(`/student/teams/${team.id}`)}
      >
        View Team Details
        <ArrowRight size={16} />
      </button>
    </article>
  );
}

function MyTeams({ studentId }: MyTeamsProps) {
  const queryClient = useQueryClient();

  const [showCreateForm, setShowCreateForm] = useState(false);
  const [selectedHackathon, setSelectedHackathon] = useState("");
  const [teamName, setTeamName] = useState("");
  const [message, setMessage] = useState("");

  const {
    data: teams = [],
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["student-teams", studentId],
    queryFn: () => getStudentTeams(studentId!),
    enabled: Boolean(studentId),
  });

  const { data: hackathons = [], isLoading: hackathonsLoading } = useQuery({
    queryKey: ["published-hackathons"],
    queryFn: getPublishedHackathons,
    enabled: Boolean(studentId),
  });

  const createTeamMutation = useMutation({
    mutationFn: () =>
      createTeam(selectedHackathon, {
        teamName: teamName.trim(),
        leaderStudentId: studentId!,
      }),

    onSuccess: async () => {
      setMessage("Team created successfully!");
      setTeamName("");
      setSelectedHackathon("");
      setShowCreateForm(false);

      await queryClient.invalidateQueries({
        queryKey: ["student-teams", studentId],
      });

      await queryClient.invalidateQueries({
        queryKey: ["team-members"],
      });
    },

    onError: (error) => {
      console.error("Team creation failed:", error);
      setMessage("Unable to create team. Please try again.");
    },
  });

  const handleCreateTeam = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setMessage("");

    if (!selectedHackathon || !teamName.trim()) {
      setMessage("Please select a hackathon and enter a team name.");
      return;
    }

    createTeamMutation.mutate();
  };

  const hackathonNames = new Map(
    hackathons.map((hackathon) => [hackathon.id, hackathon.title]),
  );

  return (
    <section className="my-teams-page">
      <div className="my-teams-heading">
        <div>
          <span className="my-teams-eyebrow">YOUR COLLABORATIONS</span>
          <h1>My Teams</h1>
          <p>View and manage the teams you belong to.</p>
        </div>

        {studentId && (
          <button
            className="create-team-button"
            onClick={() => {
              setShowCreateForm(!showCreateForm);
              setMessage("");
            }}
          >
            {showCreateForm ? <X size={18} /> : <Plus size={18} />}
            {showCreateForm ? "Close" : "Create Team"}
          </button>
        )}
      </div>

      {message && (
        <div className="team-feedback" role="status">
          {message}
        </div>
      )}

      {showCreateForm && studentId && (
        <form className="create-team-form" onSubmit={handleCreateTeam}>
          <h2>Create a New Team</h2>
          <p>Select a published hackathon and choose your team name.</p>

          <div className="team-form-field">
            <label htmlFor="hackathon-select">Select Hackathon</label>

            <select
              id="hackathon-select"
              value={selectedHackathon}
              onChange={(event) => setSelectedHackathon(event.target.value)}
              required
            >
              <option value="">
                {hackathonsLoading
                  ? "Loading hackathons..."
                  : "Choose a hackathon"}
              </option>

              {hackathons.map((hackathon) => (
                <option key={hackathon.id} value={hackathon.id}>
                  {hackathon.title} ({hackathon.minTeamSize}-
                  {hackathon.maxTeamSize} members)
                </option>
              ))}
            </select>

            {!hackathonsLoading && hackathons.length === 0 && (
              <small>No published hackathons are currently available.</small>
            )}
          </div>

          <div className="team-form-field">
            <label htmlFor="team-name">Team Name</label>

            <input
              id="team-name"
              type="text"
              placeholder="Enter your team name"
              value={teamName}
              onChange={(event) => setTeamName(event.target.value)}
              maxLength={100}
              required
            />
          </div>

          <button
            type="submit"
            className="create-team-submit"
            disabled={
              createTeamMutation.isPending ||
              hackathonsLoading ||
              hackathons.length === 0
            }
          >
            {createTeamMutation.isPending ? "Creating..." : "Create Team"}
          </button>
        </form>
      )}

      {!studentId ? (
        <div className="my-teams-message">
          <UserRound size={30} />
          <h3>Student profile not connected</h3>
          <p>Your teams will appear here once your account is connected.</p>
        </div>
      ) : isLoading ? (
        <div className="my-teams-message">
          <p>Loading your teams...</p>
        </div>
      ) : isError ? (
        <div className="my-teams-message">
          <p>Unable to load your teams.</p>
          <button onClick={() => refetch()}>
            <RefreshCw size={16} />
            Try Again
          </button>
        </div>
      ) : teams.length === 0 ? (
        <div className="my-teams-message">
          <Users size={30} />
          <h3>You haven't joined any teams yet</h3>
          <p>Create a team or accept an invitation to get started.</p>
        </div>
      ) : (
        <div className="my-teams-grid">
          {teams.map((team) => (
            <TeamCard
              key={team.id}
              team={team}
              hackathonTitle={hackathonNames.get(team.hackathonId)}
            />
          ))}
        </div>
      )}
    </section>
  );
}

export default MyTeams;
