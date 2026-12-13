import { useParams, useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import {
  ArrowLeft,
  CalendarDays,
  MapPin,
  Users,
  IndianRupee,
  Globe,
  Clock,
} from "lucide-react";

import { getHackathonById } from "../../services/hackathonService";
import "./HackathonDetails.css";

function HackathonDetails() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const {
    data: hackathon,
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["hackathon", id],
    queryFn: () => getHackathonById(id!),
    enabled: Boolean(id),
  });

  const formatDate = (date: string | null) => {
    if (!date) return "Not specified";

    return new Date(date).toLocaleString("en-IN", {
      day: "numeric",
      month: "long",
      year: "numeric",
      hour: "numeric",
      minute: "2-digit",
    });
  };

  const formatFee = (fee: number, currency: string) => {
    if (fee === 0) return "Free";

    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currency || "INR",
      maximumFractionDigits: 0,
    }).format(fee);
  };

  if (isLoading) {
    return <div className="details-message">Loading hackathon details...</div>;
  }

  if (isError || !hackathon) {
    return (
      <div className="details-message details-error">
        <h2>Unable to load hackathon</h2>
        <p>The hackathon may not exist or could not be loaded.</p>

        <button onClick={() => refetch()}>Try again</button>

        <button onClick={() => navigate("/hackathons")}>
          Back to hackathons
        </button>
      </div>
    );
  }

  const location =
    hackathon.mode === "ONLINE"
      ? "Online event"
      : [hackathon.venue, hackathon.city, hackathon.state, hackathon.country]
          .filter(Boolean)
          .join(", ") || "Location not specified";

  return (
    <section className="hackathon-details-page">
      <button
        className="details-back-button"
        onClick={() => navigate("/hackathons")}
      >
        <ArrowLeft size={18} />
        Back to hackathons
      </button>

      <div className="details-hero">
        <div className="details-hero-top">
          <span className="details-domain">
            {hackathon.domain || "General"}
          </span>

          <span
            className={`details-status status-${hackathon.registrationStatus.toLowerCase()}`}
          >
            {hackathon.registrationStatus.replaceAll("_", " ")}
          </span>
        </div>

        <h1>{hackathon.title}</h1>

        <p>{hackathon.description}</p>

        <div className="details-quick-info">
          <span>
            <CalendarDays size={17} />
            {formatDate(hackathon.startDate)}
          </span>

          <span>
            <MapPin size={17} />
            {location}
          </span>

          <span>
            <Users size={17} />
            {hackathon.minTeamSize}–{hackathon.maxTeamSize} members
          </span>
        </div>
      </div>

      <div className="details-content-grid">
        <div className="details-main-content">
          <article className="details-card">
            <h2>About this Hackathon</h2>
            <p>{hackathon.description}</p>
          </article>

          <article className="details-card">
            <h2>Eligibility and Team Requirements</h2>

            <div className="details-info-row">
              <Users size={19} />
              <div>
                <strong>Team size</strong>
                <span>
                  Minimum {hackathon.minTeamSize} and maximum{" "}
                  {hackathon.maxTeamSize} members
                </span>
              </div>
            </div>

            <div className="details-info-row">
              <Globe size={19} />
              <div>
                <strong>Participation mode</strong>
                <span>{hackathon.mode}</span>
              </div>
            </div>

            <div className="details-info-row">
              <div>
                <strong>Eligibility</strong>
                <span>
                  {hackathon.eligibilityDescription ||
                    "Eligibility details have not been specified."}
                </span>
              </div>
            </div>
          </article>

          <article className="details-card">
            <h2>Event Schedule</h2>

            <div className="details-info-row">
              <CalendarDays size={19} />
              <div>
                <strong>Event starts</strong>
                <span>{formatDate(hackathon.startDate)}</span>
              </div>
            </div>

            <div className="details-info-row">
              <CalendarDays size={19} />
              <div>
                <strong>Event ends</strong>
                <span>{formatDate(hackathon.endDate)}</span>
              </div>
            </div>

            <div className="details-info-row">
              <Clock size={19} />
              <div>
                <strong>Registration opens</strong>
                <span>{formatDate(hackathon.registrationStart)}</span>
              </div>
            </div>

            <div className="details-info-row">
              <Clock size={19} />
              <div>
                <strong>Registration deadline</strong>
                <span>{formatDate(hackathon.registrationDeadline)}</span>
              </div>
            </div>
          </article>
        </div>

        <aside className="details-sidebar">
          <article className="details-card registration-card">
            <span className="fee-label">Registration Fee</span>

            <div className="details-fee">
              <IndianRupee size={23} />
              {formatFee(hackathon.registrationFee, hackathon.currency)}
            </div>

            <div className="details-registration-status">
              Registration:{" "}
              <strong>
                {hackathon.registrationStatus.replaceAll("_", " ")}
              </strong>
            </div>

            <button
              className="details-register-button"
              disabled={hackathon.registrationStatus !== "OPEN"}
              onClick={() => {
                navigate(`/hackathons/${hackathon.id}/register`);
              }}
            >
              {hackathon.registrationStatus === "OPEN"
                ? "Register Now"
                : "Registration Unavailable"}
            </button>

            <p className="details-register-note">
              Team registration requirements apply.
            </p>
          </article>

          <article className="details-card">
            <h2>Event Location</h2>

            <div className="details-info-row">
              <MapPin size={19} />
              <div>
                <strong>{hackathon.mode}</strong>
                <span>{location}</span>
              </div>
            </div>

            {hackathon.onlineUrl && (
              <a
                className="details-online-link"
                href={hackathon.onlineUrl}
                target="_blank"
                rel="noreferrer"
              >
                Visit event link
              </a>
            )}
          </article>
        </aside>
      </div>
    </section>
  );
}

export default HackathonDetails;

