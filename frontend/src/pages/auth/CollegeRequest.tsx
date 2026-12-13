import { useState } from "react";
import { Link } from "react-router-dom";
import ThemeToggle from "../../components/common/ThemeToggle";
import api from "../../services/api";
import { errorMessage, fields, type ApplicationStatus } from "../../services/management";
import { CollegePicker, ContactFields, Status } from "../ProfileFields";
import "../Profiles.css";
import "./AuthPage.css";

const pages = {
  college: { title: "Register a college", path: "/colleges", submit: "Request college verification" },
  representative: { title: "Request representative access", path: "/college-representatives", submit: "Submit request" },
  status: { title: "Check application status", path: "/college-representatives/status", submit: "Check status" },
};

export default function CollegeRequest({ mode }: { mode: keyof typeof pages }) {
  const [result, setResult] = useState<ApplicationStatus>();
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const page = pages[mode];
  const checking = mode === "status";

  async function submit(form: HTMLFormElement) {
    const { applicantEmail, password, designation, fullName, collegeId, name, ...contact } = fields(form);
    if (new TextEncoder().encode(password).length > 72 || !password.trim()) {
      setError("Enter a password of up to 72 bytes.");
      return;
    }
    const credentials = { email: applicantEmail, password };
    const representative = { ...credentials, designation, fullName };
    const body = checking ? credentials : mode === "college"
      ? { name, contact, representative } : { collegeId, representative };
    setPending(true);
    setError("");
    try {
      const { data } = await api.post<{data: ApplicationStatus}>(page.path, body);
      setResult(data.data);
    } catch (e) { setError(errorMessage(e)); } finally { setPending(false); }
  }

  return <main className="auth-screen">
    <header>
      <Link to="/" className="auth-logo"><span>H</span>HackTrack</Link>
      <ThemeToggle />
    </header>
    <section className="auth-card signup">
      <h1>{result ? checking ? "Request status" : "Request submitted" : page.title}</h1>
      {result ? <div className="auth-notice" role="status">
        <strong>{result.collegeName}</strong>
        <p>College <Status value={result.collegeStatus} /></p>
        <p>Representative <Status value={result.representativeStatus} /></p>
        <p>Access requires approval of both requests and a representative role.</p>
      </div> : <>
        <p>{checking ? "Use the email and password from your application."
          : "Create a new representative account. An administrator must approve access."}</p>
        <form onSubmit={event => { event.preventDefault(); void submit(event.currentTarget); }}>
          <fieldset disabled={pending}>
            {mode === "college" && <>
              <label className="wide">College name<input name="name" required maxLength={200} /></label>
              <ContactFields />
            </>}
            {mode === "representative" && <CollegePicker />}
            {!checking && <>
              <h2 className="wide">Representative details</h2>
              <label>Full name<input name="fullName" required maxLength={150} autoComplete="name" /></label>
              <label>Designation<input name="designation" required maxLength={100} /></label>
            </>}
            <label>Representative email<input name="applicantEmail" required type="email" maxLength={255} autoComplete="username" /></label>
            <label>Password<input name="password" type="password" required minLength={checking ? 1 : 12}
              autoComplete={checking ? "current-password" : "new-password"} />
              {!checking && <small>Use at least 12 characters.</small>}</label>
          </fieldset>
          {error && <p role="alert">{error}</p>}
          <button className="auth-submit" disabled={pending}>{pending ? "Please wait…" : page.submit}</button>
        </form>
      </>}
      <footer className="request-links">
        {mode !== "college" && <Link to="/college/register">Register a college</Link>}
        {mode !== "representative" && <Link to="/college/request">Request access to an existing college</Link>}
        {!checking && <Link to="/college/status">Check application status</Link>}
        <Link to="/login">Back to sign in</Link>
      </footer>
    </section>
  </main>;
}
