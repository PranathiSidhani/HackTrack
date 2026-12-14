import { useState } from "react";
import { useNavigate, useParams, Navigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CalendarDays, Users, ArrowLeft, CheckCircle2 } from "lucide-react";

import { useAuth } from "../../context/useAuth";
import { getHackathonById } from "../../services/hackathonService";
import { getStudentTeams } from "../../services/teamService";
import {
  registerTeam,
  getStudentRegistrations,
} from "../../services/registrationService";

import "./RegisterForHackathon.css";

function RegisterForHackathon() {
  const { user } = useAuth();
  const { id: hackathonId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [selectedTeam, setSelectedTeam] = useState("");
  const [message, setMessage] = useState("");

  const studentId = user?.studentId ?? undefined;
  const isStudent = user?.role === "student";

  const {
    data: hackathon,
    isLoading: hackathonLoading,
    isError: hackathonError,
  } = useQuery({
    queryKey: ["hackathon", hackathonId],
    queryFn: () => getHackathonById(hackathonId!),
    enabled: Boolean(hackathonId),
  });

  const {
    data: teams = [],
    isLoading: teamsLoading,
    isError: teamsError,
  } = useQuery({
    queryKey: ["student-teams", studentId],
    queryFn: () => getStudentTeams(studentId!),
    enabled: Boolean(studentId) && isStudent,
  });

  const {
    data: registrations = [],
    isLoading: registrationsLoading,
    isError: registrationsError,
  } = useQuery({
    queryKey: ["student-registrations", studentId],
    queryFn: () => getStudentRegistrations(studentId!),
    enabled: Boolean(studentId) && isStudent,
  });

  const eligibleTeams = teams.filter(
    (team) => team.hackathonId === hackathonId,
  );

  const registeredTeamIds = registrations
    .filter((registration) => registration.hackathonId === hackathonId)
    .map((registration) => registration.teamId);

  const availableTeams = eligibleTeams.filter(
    (team) => !registeredTeamIds.includes(team.id),
  );

  const registrationMutation = useMutation({
    mutationFn: () =>
      registerTeam(hackathonId!, {
        teamId: selectedTeam,
        studentId: studentId!,
      }),

    onSuccess: async (registration) => {
      setMessage(
        registration.status === "PENDING_PAYMENT"
          ? "Registration created. Payment is pending."
          : "Your team has been registered successfully!",
      );
      setSelectedTeam("");

      await queryClient.invalidateQueries({
        queryKey: ["student-registrations", studentId],
      });

      await queryClient.invalidateQueries({
        queryKey: ["hackathon-registrations", hackathonId],
      });
    },

    onError: (error) => {
      console.error("Registration failed:", error);
      setMessage(
        "Unable to complete registration. Please check the details and try again.",
      );
    },
  });

  const handleRegistration = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setMessage("");

    if (!selectedTeam) {
      setMessage("Please select a team.");
      return;
    }

    if (!hackathon || hackathon.registrationStatus !== "OPEN") {
      setMessage("Registration is currently not open.");
      return;
    }

    registrationMutation.mutate();
  };

  if (!user) {
    return <Navigate to="/login?portal=student" replace />;
  }

  if (!isStudent) {
    return (
      <div className="registration-page-message">
        <h2>Student access required</h2>
        <p>Only student accounts can register for hackathons.</p>
        <button type="button" onClick={() => navigate("/dashboard")}>
          Go to Dashboard
        </button>
      </div>
    );
  }

  if (hackathonLoading) {
    return (
      <div className="registration-page-message">
        Loading hackathon details...
      </div>
    );
  }

  if (hackathonError || !hackathon) {
    return (
      <div className="registration-page-message">
        Unable to load hackathon details.
      </div>
    );
  }

  if (!studentId) {
    return (
      <div className="registration-page-message">
        <Users size={32} />
        <h2>Student profile incomplete</h2>
        <p>Your student profile is not linked to your account.</p>
        <button type="button" onClick={() => navigate("/student/profile")}>
          Complete Profile
        </button>
      </div>
    );
  }

  const registrationOpen = hackathon.registrationStatus === "OPEN";

  return (
    <section className="register-hackathon-page">
      <button
        type="button"
        className="registration-back-button"
        onClick={() => navigate(`/hackathons/${hackathonId}`)}
      >
        <ArrowLeft size={17} />
        Back to Hackathon
      </button>

      <div className="register-hackathon-heading">
        <span>HACKATHON REGISTRATION</span>
        <h1>Register Your Team</h1>
        <p>Select one of your teams to register for this hackathon.</p>
      </div>

      <div className="register-hackathon-card">
        <div className="register-hackathon-info">
          <h2>{hackathon.title}</h2>
          <p>{hackathon.description}</p>

          <div className="register-hackathon-meta">
            <span>
              <CalendarDays size={16} />
              {new Date(hackathon.startDate).toLocaleDateString()}
            </span>
            <span>
              <Users size={16} />
              {hackathon.minTeamSize}–{hackathon.maxTeamSize} members
            </span>
          </div>
        </div>

        <form onSubmit={handleRegistration}>
          {registrationOpen ? (
            <>
              <label htmlFor="registration-team">Select Your Team</label>

              {teamsLoading || registrationsLoading ? (
                <p>Loading your teams...</p>
              ) : teamsError || registrationsError ? (
                <div className="registration-feedback" role="alert">
                  Unable to load your teams or registrations. Please refresh and
                  try again.
                </div>
              ) : availableTeams.length === 0 ? (
                <div className="registration-no-teams">
                  <Users size={25} />

                  {eligibleTeams.length === 0 ? (
                    <>
                      <h3>No teams found for this hackathon</h3>
                      <p>
                        Create or join a team for this hackathon before
                        registering.
                      </p>
                    </>
                  ) : (
                    <>
                      <h3>All your teams are already registered</h3>
                      <p>
                        You have already registered all your teams for this
                        hackathon.
                      </p>
                    </>
                  )}

                  <button
                    type="button"
                    onClick={() => navigate("/student/teams")}
                  >
                    Go to My Teams
                  </button>
                </div>
              ) : (
                <>
                  <select
                    id="registration-team"
                    value={selectedTeam}
                    onChange={(event) => setSelectedTeam(event.target.value)}
                    required
                  >
                    <option value="">Choose your team</option>
                    {availableTeams.map((team) => (
                      <option key={team.id} value={team.id}>
                        {team.teamName}
                      </option>
                    ))}
                  </select>

                  <p className="registration-team-hint">
                    Only teams created for this hackathon are displayed.
                  </p>

                  <button
                    type="submit"
                    className="registration-submit-button"
                    disabled={!selectedTeam || registrationMutation.isPending}
                  >
                    {registrationMutation.isPending
                      ? "Registering..."
                      : "Confirm Registration"}
                  </button>
                </>
              )}
            </>
          ) : (
            <div className="registration-feedback" role="status">
              {hackathon.registrationStatus === "NOT_STARTED"
                ? "Registration has not started yet."
                : "Registration is closed for this hackathon."}
            </div>
          )}

          {message && (
            <div className="registration-feedback" role="status">
              {message}
            </div>
          )}

          {registrationMutation.isSuccess && (
            <div className="registration-success">
              <CheckCircle2 size={18} />
              {message}
            </div>
          )}
        </form>
      </div>
    </section>
  );
}

export default RegisterForHackathon;
