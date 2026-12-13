import { useEffect, useRef, useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { applyChange, type Change, type Verification } from "../services/admin";
import { errorMessage } from "../services/management";
import "./Profiles.css";
import "./Admin.css";

export function Badge({ status }: { status: Verification }) {
  return <span className="profile-status" data-status={status}>
    {status === "VERIFIED" ? "Approved" : status === "PENDING" ? "Pending" : "Rejected"}
  </span>;
}

export function Confirm({ change, close }: { change: Change; close: (success: boolean) => void }) {
  const ref = useRef<HTMLDialogElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const client = useQueryClient();

  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);

  return <dialog ref={ref} className="admin-confirm" aria-labelledby="decision-title"
    onCancel={event => { event.preventDefault(); if (!busy) close(false); }}>
    <h3 id="decision-title">{change.title}?</h3>
    <p>{change.description}</p>
    <form onSubmit={async event => {
      event.preventDefault();
      const reason = String(new FormData(event.currentTarget).get("reason")).trim();
      if (!reason) { setError("Enter a reason for the record."); return; }
      setBusy(true);
      try {
        await applyChange(change, reason);
        await Promise.all(["admin", "verified-colleges"].map(key => client.invalidateQueries({ queryKey: [key] })));
        close(true);
      } catch (e) { setError(errorMessage(e)); setBusy(false); }
    }}>
      <label>Reason for this decision
        <textarea name="reason" required maxLength={500} rows={3} disabled={busy} />
      </label>
      {error && <p role="alert">{error}</p>}
      <div className="profile-actions">
        <button type="button" disabled={busy} onClick={() => close(false)}>Cancel</button>
        <button className={change.destructive ? "profile-button danger" : "profile-button"} disabled={busy}>
          {busy ? "Saving…" : "Confirm"}
        </button>
      </div>
    </form>
  </dialog>;
}
