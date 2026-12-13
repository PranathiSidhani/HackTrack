import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { collegeDetails, type Change } from "../services/admin";
import { errorMessage, fields } from "../services/management";
import { ContactFields } from "./ProfileFields";
import { Badge, Confirm } from "./AdminTools";

export default function AdminCollege() {
  const { id = "" } = useParams();
  const query = useQuery({ queryKey: ["admin", "college", id], queryFn: () => collegeDetails(id) });
  const [editing, setEditing] = useState(false);
  const [change, setChange] = useState<Change>();
  const [notice, setNotice] = useState("");
  const record = query.data;
  if (query.isPending) return <p role="status">Loading request…</p>;
  if (!record || query.isError) return <p role="alert">{errorMessage(query.error)} <button onClick={() => query.refetch()}>Retry</button></p>;
  const c = record.contact;

  function decide(approve: boolean, title: string, applicantId?: string) {
    const detail = applicantId ? "Approval grants college representative access. Rejection closes this request."
      : approve ? "Representative applications still require a separate decision."
      : "All pending representative applications for this college will also be rejected.";
    setChange({
      title: (approve ? "Approve " : "Reject ") + title,
      description: detail,
      path: applicantId ? "/admin/representatives/" + applicantId + "/verify" : "/colleges/" + id + "/verify",
      body: { status: approve ? "VERIFIED" : "REJECTED" },
      destructive: !approve,
    });
  }

  return <section className="profile-panel admin-panel">
    <div className="profile-heading">
      <div><h2>{record.name}</h2><Badge status={record.verificationStatus} /></div>
      <div className="profile-actions">
        <Link to="/admin/colleges/verification">Pending requests</Link>
        <Link to="/admin/colleges">College records</Link>
      </div>
    </div>
    {notice && <p role="status">{notice}</p>}
    {editing ? <form onSubmit={event => {
      event.preventDefault();
      const { name, ...contact } = fields(event.currentTarget);
      setChange({ title: "Save college record", description: record.name + " · " + name,
        path: "/admin/colleges/" + id, body: { name, contact }, edit: true });
    }}>
      <fieldset>
        <label className="wide">College name<input required name="name" maxLength={200} defaultValue={record.name} /></label>
        <ContactFields value={c} />
      </fieldset>
      <div className="profile-actions">
        <button className="profile-button">Save changes</button>
        <button type="button" onClick={() => setEditing(false)}>Cancel</button>
      </div>
    </form> : <>
      <dl>
        <div><dt>Submitted</dt><dd>{new Date(record.createdAt).toLocaleString()}</dd></div>
        <div><dt>Website</dt><dd>{c.website || "Not provided"}</dd></div>
        <div><dt>College email</dt><dd>{c.email || "Not provided"}</dd></div>
        <div><dt>Phone</dt><dd>{c.phoneNumber || "Not provided"}</dd></div>
        <div className="wide"><dt>Address</dt><dd>{[c.addressLine1,c.addressLine2,c.city,c.state,c.country,c.postalCode].filter(Boolean).join(", ")}</dd></div>
      </dl>
      <div className="profile-actions">
        {record.verificationStatus === "PENDING" && <>
          <button className="profile-button" onClick={() => decide(true, record.name)}>Approve college</button>
          <button className="remove" onClick={() => decide(false, record.name)}>Reject college</button>
        </>}
        <button onClick={() => setEditing(true)}>Edit record</button>
      </div>
    </>}

    <h3 className="admin-section">College representatives</h3>
    {!record.representatives.length && <p>No applications received.</p>}
    {record.representatives.map(rep => <article key={rep.id} className="admin-row">
      <div><strong>{rep.fullName}</strong> <Badge status={rep.verificationStatus}/>
        <p>{rep.designation} · {rep.email}</p>
        <p>Applied {new Date(rep.createdAt).toLocaleString()}</p>
        {!rep.active && <p>Account inactive</p>}
        {rep.verificationStatus === "PENDING" && record.verificationStatus !== "VERIFIED" && <p>College approval required first.</p>}
      </div>
      {rep.verificationStatus === "PENDING" && <div className="profile-actions">
        <button className="profile-button" disabled={!rep.active || editing || record.verificationStatus !== "VERIFIED"}
          onClick={() => decide(true, rep.fullName, rep.id)}>Approve representative</button>
        <button className="remove" disabled={editing} onClick={() => decide(false, rep.fullName, rep.id)}>Reject representative</button>
      </div>}
    </article>)}

    <h3 className="admin-section">Decision history</h3>
    {!record.history.length && <p>No decisions recorded.</p>}
    {record.history.map((event, index) => {
      const target = record.representatives.find(r => r.id === event.targetId)?.fullName ?? record.name;
      const action = event.action === "EDIT" ? "Record updated" : event.newValue === "VERIFIED" ? "Approved" : "Rejected";
      return <article key={index} className="admin-row">
        <div><strong>{target} · {action}</strong>
          <p>{event.reason}</p><small>{event.administrator} · {new Date(event.recordedAt).toLocaleString()}</small>
        </div>
      </article>;
    })}
    {change && <Confirm change={change} close={saved => {
      setChange(undefined);
      if (saved) { setEditing(false); setNotice(change.edit ? "Record saved." : "Decision recorded."); }
    }} />}
  </section>;
}
