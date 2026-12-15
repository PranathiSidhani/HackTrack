import { useQuery } from "@tanstack/react-query";
import { ClipboardList, RefreshCw, ExternalLink } from "lucide-react";
import { Link } from "react-router-dom";

import { getStudentRegistrations } from "../../services/registrationService";
import { getHackathonById } from "../../services/hackathonService";
import { getTeamById } from "../../services/teamService";

import type { Registration } from "../../types/registrations/registration";

import "./MyRegistrations.css";

interface MyRegistrationsProps {
  studentId?: string;
}

function MyRegistrations({ studentId }: MyRegistrationsProps) {
  const {
    data: registrations = [],
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["student-registrations", studentId],
    queryFn: () => getStudentRegistrations(studentId!),
    enabled: Boolean(studentId),
  });

  if (!studentId) {
    return (
      <section className="my-registrations-page">
        <div className="registrations-heading">
          <span className="registrations-eyebrow">YOUR HACKATHON JOURNEY</span>
          <h1>My Registrations</h1>
          <p>Track the status of your hackathon registrations.</p>
        </div>

        <div className="registrations-message">
          <ClipboardList size={30} />
          <h3>Student profile not connected</h3>
          <p>
            Your registrations will appear here once your account is connected.
          </p>
        </div>
      </section>
    );
  }

  return (
    <section className="my-registrations-page">
      <div className="registrations-heading">
        <div>
          <span className="registrations-eyebrow">YOUR HACKATHON JOURNEY</span>
          <h1>My Registrations</h1>
          <p>Track the status of your hackathon registrations.</p>
        </div>
      </div>

      {isLoading ? (
        <div className="registrations-message">
          <p>Loading your registrations...</p>
        </div>
      ) : isError ? (
        <div className="registrations-message">
          <p>Unable to load your registrations.</p>
          <button type="button" onClick={() => refetch()}>
            <RefreshCw size={16} />
            Try Again
          </button>
        </div>
      ) : registrations.length === 0 ? (
        <div className="registrations-message">
          <ClipboardList size={30} />
          <h3>No registrations yet</h3>
          <p>
            Once your team registers for a hackathon, its details will appear
            here.
          </p>
          <Link to="/hackathons" className="registrations-discover-link">
            Explore Hackathons
          </Link>
        </div>
      ) : (
        <div className="registrations-list">
          {registrations.map((registration) => (
            <RegistrationCard
              key={registration.id}
              registration={registration}
            />
          ))}
        </div>
      )}
    </section>
  );
}

interface RegistrationCardProps {
  registration: Registration;
}

function RegistrationCard({ registration }: RegistrationCardProps) {
  const { data: hackathon, isLoading: hackathonLoading } = useQuery({
    queryKey: ["hackathon", registration.hackathonId],
    queryFn: () => getHackathonById(registration.hackathonId),
  });

  const { data: team, isLoading: teamLoading } = useQuery({
    queryKey: ["team", registration.teamId],
    queryFn: () => getTeamById(registration.teamId),
  });

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });

  return (
    <article className="registration-card">
      <div className="registration-card-top">
        <div className="registration-icon">
          <ClipboardList size={21} />
        </div>

        <span
          className={`registration-status registration-status-${registration.status.toLowerCase()}`}
        >
          {registration.status.replace("_", " ")}
        </span>
      </div>

      <h3>
        {hackathonLoading
          ? "Loading hackathon..."
          : hackathon?.title || "Hackathon details unavailable"}
      </h3>

      <p>
        <strong>Team:</strong>{" "}
        {teamLoading
          ? "Loading team..."
          : team?.teamName || "Team details unavailable"}
      </p>

      <p>
        <strong>Registration ID:</strong> {registration.id}
      </p>

      <p className="registration-date">
        Registered on: {formatDate(registration.registeredAt)}
      </p>

      {registration.status === "PENDING_PAYMENT" && (
        <div className="registration-payment-message">
          Payment is pending for this registration.
        </div>
      )}

      <Link
        to={`/hackathons/${registration.hackathonId}`}
        className="registration-details-link"
      >
        View Hackathon
        <ExternalLink size={15} />
      </Link>
    </article>
  );
}

export default MyRegistrations;
