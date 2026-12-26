import { useState } from "react";
import { Link } from "react-router-dom";
import ThemeToggle from "../../components/common/ThemeToggle";
import {
  checkOrganizerApplicationStatus,
  type OrganizerApplication,
} from "../../services/organizerService";
import { errorMessage } from "../../services/management";
import { Status } from "../ProfileFields";
import "../Profiles.css";
import "../auth/AuthPage.css";
import "./OrganizerApplicationStatus.css";

export default function OrganizerApplicationStatus() {
  const [result, setResult] = useState<OrganizerApplication>();
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(form: HTMLFormElement) {
    const data = new FormData(form);
    const email = String(data.get("email") ?? "").trim();
    const password = String(data.get("password") ?? "");

    setPending(true);
    setError("");
    setResult(undefined);

    try {
      const application = await checkOrganizerApplicationStatus(
        email,
        password,
      );
      setResult(application);
      form.reset();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setPending(false);
    }
  }

  return (
    <main className="auth-screen">
      <header>
        <Link to="/" className="auth-logo">
          <span>H</span>HackTrack
        </Link>
        <ThemeToggle />
      </header>

      <section className="auth-card signup organizer-status-card">
        <h1>Organizer application status</h1>

        <p>
          Enter the email and password you used when submitting your organizer
          application.
        </p>

        <form
          onSubmit={(event) => {
            event.preventDefault();
            void submit(event.currentTarget);
          }}
        >
          <fieldset disabled={pending}>
            <label className="wide">
              Registered email
              <input
                name="email"
                type="email"
                required
                maxLength={255}
                autoComplete="username"
              />
            </label>

            <label className="wide">
              Application password
              <input
                name="password"
                type="password"
                required
                autoComplete="current-password"
              />
            </label>
          </fieldset>

          {error && <p role="alert">{error}</p>}

          <button className="auth-submit" disabled={pending}>
            {pending ? "Checking..." : "Check application status"}
          </button>
        </form>

        {result && (
          <div className="auth-notice" role="status">
            <h2>Application details</h2>

            <p>
              <strong>Name:</strong> {result.fullName}
            </p>
            <p>
              <strong>Email:</strong> {result.email}
            </p>
            <p>
              <strong>College:</strong> {result.collegeName}
            </p>
            <p>
              <strong>Designation:</strong> {result.designation}
            </p>

            <p>
              <strong>Status: </strong>
              <Status value={result.status} />
            </p>

            {result.collegeDecisionReason && (
              <p>
                <strong>College decision:</strong>{" "}
                {result.collegeDecisionReason}
              </p>
            )}

            {result.adminDecisionReason && (
              <p>
                <strong>Administrator decision:</strong>{" "}
                {result.adminDecisionReason}
              </p>
            )}

            {result.status === "PENDING_COLLEGE" && (
              <p>
                Your application is waiting for college representative approval.
              </p>
            )}

            {result.status === "PENDING_ADMIN" && (
              <p>
                Your college has approved your application. It is waiting for
                administrator approval.
              </p>
            )}

            {result.status === "APPROVED" && (
              <p>
                Your organizer application has been approved. You can now sign
                in.
              </p>
            )}

            {(result.status === "COLLEGE_REJECTED" ||
              result.status === "ADMIN_REJECTED") && (
              <p>
                Your application was rejected. Please review the decision reason
                above.
              </p>
            )}
          </div>
        )}

        {/* <footer className="request-links">
          <Link to="/organizer/apply">Apply as an organizer</Link>
          <Link to="/login">Back to sign in</Link>
          <Link to="/">Back to home</Link>
        </footer> */}

        <footer className="request-links organizer-status-links">
          <div className="organizer-status-apply">
            <span>New application?</span>
            <Link to="/organizer/apply">Apply as an organizer →</Link>
          </div>

          <div className="organizer-status-navigation">
            <Link to="/login?portal=organizer">Back to sign in</Link>
            <span>·</span>
            <Link to="/">Back to home</Link>
          </div>
        </footer>
      </section>
    </main>
  );
}
