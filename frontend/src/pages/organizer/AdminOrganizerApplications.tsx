import { useEffect, useRef, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import {
  getAdminPendingOrganizerApplications,
  submitAdminOrganizerDecision,
  type OrganizerApplication,
  type OrganizerDecisionOutcome,
} from "../../services/organizerService";
import { errorMessage } from "../../services/management";
import "../../pages/Profiles.css";
import "../../pages/Admin.css";

function DecisionDialog({
  application,
  outcome,
  close,
}: {
  application: OrganizerApplication;
  outcome: OrganizerDecisionOutcome;
  close: (success: boolean) => void;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const client = useQueryClient();
  const approving = outcome === "APPROVE";

  useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return;

    dialog.showModal();
    return () => dialog.close();
  }, []);

  return (
    <dialog
      ref={ref}
      className="admin-confirm"
      aria-labelledby="admin-organizer-decision-title"
      onCancel={(event) => {
        event.preventDefault();
        if (!busy) close(false);
      }}
    >
      <h3 id="admin-organizer-decision-title">
        {approving ? "Approve" : "Reject"} organizer application?
      </h3>

      <p>
        Applicant: <strong>{application.fullName}</strong>
      </p>

      <p>Approving this application grants the applicant the organizer role.</p>

      <form
        onSubmit={async (event) => {
          event.preventDefault();

          const reason = String(
            new FormData(event.currentTarget).get("reason") ?? "",
          ).trim();

          if (!reason) {
            setError("Enter a reason for this decision.");
            return;
          }

          setBusy(true);
          setError("");

          try {
            await submitAdminOrganizerDecision(application.id, {
              outcome,
              reason,
            });

            await client.invalidateQueries({
              queryKey: ["admin-organizer-applications"],
            });

            close(true);
          } catch (e) {
            setError(errorMessage(e));
            setBusy(false);
          }
        }}
      >
        <label>
          Reason for this decision
          <textarea
            name="reason"
            required
            maxLength={500}
            rows={3}
            disabled={busy}
          />
        </label>

        {error && <p role="alert">{error}</p>}

        <div className="profile-actions">
          <button type="button" disabled={busy} onClick={() => close(false)}>
            Cancel
          </button>

          <button
            className={approving ? "profile-button" : "profile-button danger"}
            disabled={busy}
          >
            {busy
              ? "Saving..."
              : approving
                ? "Confirm approval"
                : "Confirm rejection"}
          </button>
        </div>
      </form>
    </dialog>
  );
}

export default function AdminOrganizerApplications() {
  const [selected, setSelected] = useState<{
    application: OrganizerApplication;
    outcome: OrganizerDecisionOutcome;
  }>();

  const [notice, setNotice] = useState("");

  const query = useQuery({
    queryKey: ["admin-organizer-applications"],
    queryFn: getAdminPendingOrganizerApplications,
  });

  return (
    <section className="profile-panel admin-panel">
      <div className="profile-heading">
        <h2>Organizer approval requests</h2>

        <button
          className="profile-button"
          onClick={() => query.refetch()}
          disabled={query.isFetching}
        >
          {query.isFetching ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <p>
        Review applications approved by college representatives. Final approval
        grants organizer access to HackTrack.
      </p>

      {notice && <p role="status">{notice}</p>}

      {query.isPending ? (
        <p role="status">Loading organizer applications...</p>
      ) : query.isError ? (
        <p role="alert">
          {errorMessage(query.error)}{" "}
          <button onClick={() => query.refetch()}>Retry</button>
        </p>
      ) : (
        <>
          {!query.data?.length && (
            <p>No applications are waiting for administrator approval.</p>
          )}

          {query.data?.map((application) => (
            <article key={application.id} className="admin-row">
              <div>
                <h3>{application.fullName}</h3>

                <p>{application.email}</p>

                <p>
                  <strong>College:</strong> {application.collegeName}
                </p>

                <p>
                  <strong>Designation:</strong> {application.designation}
                </p>

                <p>
                  <strong>Applied:</strong>{" "}
                  {new Date(application.createdAt).toLocaleString()}
                </p>

                <p>
                  <strong>Reason for applying:</strong>
                </p>

                <p>{application.reason}</p>

                {application.collegeDecisionReason && (
                  <p>
                    <strong>College review reason:</strong>{" "}
                    {application.collegeDecisionReason}
                  </p>
                )}

                <p>
                  <strong>Status:</strong>{" "}
                  <span
                    className="profile-status"
                    data-status={application.status}
                  >
                    {application.status.replaceAll("_", " ")}
                  </span>
                </p>
              </div>

              <div className="profile-actions">
                <button
                  className="profile-button"
                  onClick={() => {
                    setNotice("");
                    setSelected({
                      application,
                      outcome: "APPROVE",
                    });
                  }}
                >
                  Approve
                </button>

                <button
                  className="profile-button danger"
                  onClick={() => {
                    setNotice("");
                    setSelected({
                      application,
                      outcome: "REJECT",
                    });
                  }}
                >
                  Reject
                </button>
              </div>
            </article>
          ))}
        </>
      )}

      {selected && (
        <DecisionDialog
          application={selected.application}
          outcome={selected.outcome}
          close={(success) => {
            setSelected(undefined);

            if (success) {
              setNotice(
                selected.outcome === "APPROVE"
                  ? "Application approved. Organizer access has been granted."
                  : "Organizer application rejected.",
              );
            }
          }}
        />
      )}
    </section>
  );
}
