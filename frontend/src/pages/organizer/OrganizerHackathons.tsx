import { useQuery } from "@tanstack/react-query";
import { CalendarDays, MapPin, Users, RefreshCw, Trophy } from "lucide-react";

import { getOrganizerHackathons } from "../../services/hackathonService";
import "./OrganizerHackathons.css";

function OrganizerHackathons() {
  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ["organizer-hackathons"],
    queryFn: getOrganizerHackathons,
  });

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });

  const getStatusClass = (status: string) =>
    `organizer-status organizer-status-${status.toLowerCase()}`;

  return (
    <section className="organizer-hackathons-page">
      <div className="organizer-hackathons-heading">
        <div>
          <span className="organizer-hackathons-eyebrow">EVENT MANAGEMENT</span>
          <h1>My Hackathons</h1>
          <p>Create, manage, and track the hackathons organized by you.</p>
        </div>

        <div className="organizer-hackathons-count">
          <Trophy size={19} />
          <span>{data ? `${data.length} Hackathons` : "Your Events"}</span>
        </div>
      </div>

      {isLoading && (
        <div className="organizer-hackathons-message">
          Loading your hackathons...
        </div>
      )}

      {isError && (
        <div className="organizer-hackathons-message organizer-hackathons-error">
          <p>Unable to load your hackathons.</p>
          <p>Check whether the backend is running and try again.</p>
          <button type="button" onClick={() => refetch()}>
            <RefreshCw size={16} />
            Try again
          </button>
        </div>
      )}

      {!isLoading && !isError && data?.length === 0 && (
        <div className="organizer-hackathons-message">
          <Trophy size={36} />
          <h3>No hackathons yet</h3>
          <p>Hackathons you create will appear here.</p>
        </div>
      )}

      {!isLoading && !isError && data && data.length > 0 && (
        <div className="organizer-hackathons-grid">
          {data.map((hackathon) => (
            <article className="organizer-hackathon-card" key={hackathon.id}>
              <div className="organizer-hackathon-card-top">
                <span className="organizer-hackathon-domain">
                  {hackathon.domain || "General"}
                </span>

                <span className={getStatusClass(hackathon.status)}>
                  {hackathon.status.replaceAll("_", " ")}
                </span>
              </div>

              <h3>{hackathon.title}</h3>

              <p className="organizer-hackathon-description">
                {hackathon.description}
              </p>

              <div className="organizer-hackathon-details">
                <span>
                  <CalendarDays size={16} />
                  {formatDate(hackathon.startDate)} –{" "}
                  {formatDate(hackathon.endDate)}
                </span>

                <span>
                  <MapPin size={16} />
                  {hackathon.mode === "ONLINE"
                    ? "Online"
                    : [hackathon.city, hackathon.country]
                        .filter(Boolean)
                        .join(", ") || hackathon.mode}
                </span>

                <span>
                  <Users size={16} />
                  {hackathon.minTeamSize}–{hackathon.maxTeamSize} members
                </span>
              </div>

              <div className="organizer-hackathon-footer">
                <div>
                  <span>Registration</span>
                  <strong>
                    {hackathon.registrationStatus.replaceAll("_", " ")}
                  </strong>
                </div>

                <div>
                  <span>Registration deadline</span>
                  <strong>{formatDate(hackathon.registrationDeadline)}</strong>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default OrganizerHackathons;
