import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/useAuth";
import api from "../services/api";
import { errorMessage, fields, loadCollege } from "../services/management";
import { ContactFields, Status } from "./ProfileFields";
import "./Profiles.css";

export default function CollegeProfile({ departments = false }: { departments?: boolean }) {
  const { user } = useAuth();
  const query = useQuery({ queryKey: ["own-college", user?.userId], queryFn: loadCollege });
  const [editing, setEditing] = useState("");
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const college = query.data;
  const current = college?.departments.find(d => d.id === editing);
  const path = "/colleges/me/departments";
  if (query.isPending) return <p role="status">Loading college…</p>;
  if (!college || query.isError) return <p role="alert">{errorMessage(query.error)} <button onClick={() => query.refetch()}>Retry</button></p>;

  async function save(action: () => Promise<unknown>, success: string) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await action();
      setEditing("");
      await query.refetch();
      setNotice(success);
    } catch (e) { setError(errorMessage(e)); } finally { setBusy(false); }
  }

  return <section className="profile-panel">
    <div className="profile-heading">
      <div><h2>{college.name}</h2><Status value={college.verificationStatus} /></div>
      <Link className="profile-button" to={departments ? "/college/profile" : "/college/departments"}>
        {departments ? "College profile" : "Manage departments"}
      </Link>
    </div>
    {notice && <p role="status">{notice}</p>}
    {error && <p role="alert">{error}</p>}
    {!departments ? <form onSubmit={event => {
      event.preventDefault();
      const contact = fields(event.currentTarget);
      void save(() => api.put("/colleges/me", contact), "College profile saved.");
    }}>
      <h3>Contact and address</h3>
      <fieldset disabled={busy}><ContactFields value={college} /></fieldset>
      <button className="profile-button" disabled={busy}>{busy ? "Saving…" : "Save profile"}</button>
    </form> : <>
      <div className="profile-heading">
        <h3>Departments ({college.departments.length})</h3>
        <button className="profile-button" disabled={busy} onClick={() => {
          setEditing("new"); setNotice(""); setError("");
        }}>Add department</button>
      </div>
      {editing && <form key={editing} onSubmit={event => {
        event.preventDefault();
        const input = fields(event.currentTarget);
        void save(() => current ? api.put(path + "/" + current.id, input) : api.post(path, input),
          current ? "Department updated." : "Department added.");
      }}>
        <fieldset disabled={busy}>
          <label>Department name<input name="name" required maxLength={150} defaultValue={current?.name} /></label>
          <label>Code<input name="code" maxLength={30} defaultValue={current?.code ?? ""} /></label>
        </fieldset>
        <div className="profile-actions">
          <button className="profile-button" disabled={busy}>{busy ? "Saving…" : "Save department"}</button>
          <button type="button" disabled={busy} onClick={() => setEditing("")}>Cancel</button>
        </div>
      </form>}
      {!college.departments.length && <p>No departments yet.</p>}
      {college.departments.map(d => <div className="department-row" key={d.id}>
        <strong>{d.name} {d.code && "(" + d.code + ")"}</strong>
        <div className="profile-actions">
          <button disabled={busy} onClick={() => { setEditing(d.id); setNotice(""); setError(""); }}>Edit</button>
          <button className="remove" disabled={busy} onClick={() => {
            if (window.confirm("Remove " + d.name + "?")) {
              void save(() => api.delete(path + "/" + d.id), "Department removed.");
            }
          }}>Remove</button>
        </div>
      </div>)}
    </>}
  </section>;
}
