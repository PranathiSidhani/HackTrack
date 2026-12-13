import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { CalendarDays, MapPin, Users, RefreshCw, Trophy } from "lucide-react";

import {
  getOrganizerHackathons,
  publishHackathon,
  cancelHackathon,
} from "../../services/hackathonService";

import type { Hackathon } from "../../types/hackathons/hackathon";

import "./MyHackathons.css";

function MyHackathons() {
  const queryClient = useQueryClient();

  const {
    data: hackathons,
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["organizer-hackathons"],
    queryFn: getOrganizerHackathons,
  });

  const publishMutation = useMutation({
    mutationFn: publishHackathon,
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["organizer-hackathons"],
      });
    },
  });

  const cancelMutation = useMutation({
    mutationFn: cancelHackathon,
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["organizer-hackathons"],
      });
    },
  });

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });

  const formatFee = (fee: number, currency: string) => {
    if (fee === 0) return "Free";

    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currency || "INR",
      maximumFractionDigits: 0,
    }).format(fee);
  };

  const getLocation = (hackathon: Hackathon) => {
    if (hackathon.mode === "ONLINE") return "Online";

    return (
      [hackathon.venue, hackathon.city, hackathon.country]
        .filter(Boolean)
        .join(", ") || hackathon.mode
    );
  };

  return (
    <section className="my-hackathons-page">
      <div className="my-hackathons-heading">
        <div>
          <span className="my-hackathons-eyebrow">ORGANIZER WORKSPACE</span>
          <h1>My Hackathons</h1>
          <p>
            Create, manage, and track all your hackathon events in one place.
          </p>
        </div>
      </div>

      <div className="my-hackathons-summary">
        <div className="my-hackathons-summary-card">
          <span>Total Hackathons</span>
          <strong>{hackathons?.length ?? 0}</strong>
        </div>

        <div className="my-hackathons-summary-card">
          <span>Published</span>
          <strong>
            {hackathons?.filter((item) => item.status === "PUBLISHED").length ??
              0}
          </strong>
        </div>

        <div className="my-hackathons-summary-card">
          <span>Drafts</span>
          <strong>
            {hackathons?.filter((item) => item.status === "DRAFT").length ?? 0}
          </strong>
        </div>

        <div className="my-hackathons-summary-card">
          <span>Completed</span>
          <strong>
            {hackathons?.filter((item) => item.status === "COMPLETED").length ??
              0}
          </strong>
        </div>
      </div>

      <div className="my-hackathons-list-heading">
        <div>
          <h2>Your Events</h2>
          <span>
            {hackathons
              ? `${hackathons.length} hackathons created`
              : "Manage your hackathons"}
          </span>
        </div>
      </div>

      {isLoading && (
        <div className="my-hackathons-message">Loading your hackathons...</div>
      )}

      {isError && (
        <div className="my-hackathons-message my-hackathons-error">
          <p>Unable to load your hackathons.</p>
          <p>Check whether the backend is running and try again.</p>
          <button type="button" onClick={() => refetch()}>
            <RefreshCw size={16} />
            Try again
          </button>
        </div>
      )}

      {!isLoading && !isError && hackathons?.length === 0 && (
        <div className="my-hackathons-message my-hackathons-empty">
          <Trophy size={38} />
          <h3>No hackathons yet</h3>
          <p>Your created hackathons will appear here once you add one.</p>
        </div>
      )}

      {!isLoading && !isError && hackathons && hackathons.length > 0 && (
        <div className="my-hackathons-grid">
          {hackathons.map((hackathon) => (
            <article className="my-hackathon-card" key={hackathon.id}>
              <div className="my-hackathon-card-top">
                <span className="my-hackathon-domain">
                  {hackathon.domain || "General"}
                </span>

                <span
                  className={`my-hackathon-status status-${hackathon.status.toLowerCase()}`}
                >
                  {hackathon.status.replaceAll("_", " ")}
                </span>
              </div>

              <h3>{hackathon.title}</h3>

              <p className="my-hackathon-description">
                {hackathon.description}
              </p>

              <div className="my-hackathon-details">
                <span>
                  <CalendarDays size={16} />
                  {formatDate(hackathon.startDate)} –{" "}
                  {formatDate(hackathon.endDate)}
                </span>

                <span>
                  <MapPin size={16} />
                  {getLocation(hackathon)}
                </span>

                <span>
                  <Users size={16} />
                  {hackathon.minTeamSize}–{hackathon.maxTeamSize} members per
                  team
                </span>
              </div>

              <div className="my-hackathon-footer">
                <div>
                  <span>Registration fee</span>
                  <strong>
                    {formatFee(hackathon.registrationFee, hackathon.currency)}
                  </strong>
                </div>

                <div className="my-hackathon-actions">
                  {hackathon.status === "DRAFT" && (
                    <button
                      type="button"
                      className="my-hackathon-publish"
                      disabled={publishMutation.isPending}
                      onClick={() => publishMutation.mutate(hackathon.id)}
                    >
                      Publish
                    </button>
                  )}

                  {hackathon.status === "PUBLISHED" && (
                    <button
                      type="button"
                      className="my-hackathon-cancel"
                      disabled={cancelMutation.isPending}
                      onClick={() => cancelMutation.mutate(hackathon.id)}
                    >
                      Cancel event
                    </button>
                  )}
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default MyHackathons;
