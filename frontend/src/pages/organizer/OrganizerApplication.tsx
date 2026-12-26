import { useState } from "react";
import { Link } from "react-router-dom";
import ThemeToggle from "../../components/common/ThemeToggle";
import {
  submitOrganizerApplication,
  type OrganizerApplication,
  type OrganizerApplicationRequest,
} from "../../services/organizerService";
import { errorMessage } from "../../services/management";
import { CollegePicker } from "../ProfileFields";
import "../Profiles.css";
import "../auth/AuthPage.css";
import "./OrganizerApplication.css";

export default function OrganizerApplication() {
  const [result, setResult] = useState<OrganizerApplication>();
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(form: HTMLFormElement) {
    const data = new FormData(form);
    const password = String(data.get("password") ?? "");

    if (
      !password.trim() ||
      password.length < 12 ||
      new TextEncoder().encode(password).length > 72
    ) {
      setError(
        "Password must contain at least 12 characters and be at most 72 bytes.",
      );
      return;
    }

    const application: OrganizerApplicationRequest = {
      fullName: String(data.get("fullName") ?? "").trim(),
      email: String(data.get("email") ?? "").trim(),
      password,
      phoneNumber: String(data.get("phoneNumber") ?? "").trim(),
      collegeId: String(data.get("collegeId") ?? ""),
      designation: String(data.get("designation") ?? "").trim(),
      reason: String(data.get("reason") ?? "").trim(),
    };

    setPending(true);
    setError("");

    try {
      const response = await submitOrganizerApplication(application);
      setResult(response);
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

      <section className="auth-card signup organizer-application-card">
        <h1>{result ? "Application submitted" : "Apply as an organizer"}</h1>

        {result ? (
          <div className="auth-notice" role="status">
            <strong>{result.fullName}</strong>
            <p>Your organizer application has been submitted successfully.</p>
            <p>
              College: <strong>{result.collegeName}</strong>
            </p>
            <p>
              Current status:{" "}
              <strong>{result.status.replaceAll("_", " ")}</strong>
            </p>
            <p>
              Your application will first be reviewed by your college
              representative. If approved, it will proceed to the administrator
              for final approval.
            </p>
            <p>
              Use your application email and password to check its progress.
            </p>
            <Link to="/organizer/application-status">
              Check application status
            </Link>
          </div>
        ) : (
          <>
            <p className="organizer-application-intro">
              Submit your details to request organizer access on HackTrack. Your
              college representative and an administrator must approve your
              application.
            </p>

            <form
              className="organizer-application-form"
              onSubmit={(event) => {
                event.preventDefault();
                void submit(event.currentTarget);
              }}
            >
              <fieldset disabled={pending}>
                <label className="wide">
                  Full name
                  <input
                    name="fullName"
                    required
                    maxLength={150}
                    autoComplete="name"
                  />
                </label>

                <label>
                  Email
                  <input
                    name="email"
                    type="email"
                    required
                    maxLength={255}
                    autoComplete="email"
                  />
                </label>

                <label>
                  Phone number
                  <input
                    name="phoneNumber"
                    type="tel"
                    maxLength={20}
                    autoComplete="tel"
                  />
                </label>

                <label>
                  Password
                  <input
                    name="password"
                    type="password"
                    required
                    minLength={12}
                    autoComplete="new-password"
                  />
                  <small>Use at least 12 characters.</small>
                </label>

                <CollegePicker />

                <label className="wide">
                  Designation
                  <input
                    name="designation"
                    required
                    maxLength={100}
                    placeholder="Example: Faculty Coordinator"
                  />
                </label>

                <label className="organizer-reason-field">
                  <span>Why do you want to become an organizer?</span>
                  <small>
                    Tell us about your experience, interests and motivation.
                  </small>
                  <textarea
                    name="reason"
                    required
                    maxLength={5000}
                    rows={6}
                    placeholder="Describe your experience, background and why you want to organize hackathons..."
                  />
                </label>
              </fieldset>

              {error && <p role="alert">{error}</p>}

              <button className="auth-submit" disabled={pending}>
                {pending ? "Submitting..." : "Submit organizer application"}
              </button>
            </form>
          </>
        )}

        <footer className="request-links">
          {!result && (
            <div className="organizer-status-link">
              <span>Already applied?</span>{" "}
              <Link to="/organizer/application-status">
                Check application status →
              </Link>
            </div>
          )}

          <div className="organizer-navigation-links">
            <Link to="/login?portal=organizer">Back to sign in</Link>
            <span>·</span>
            <Link to="/">Back to home</Link>
          </div>
        </footer>
      </section>
    </main>
  );
}
