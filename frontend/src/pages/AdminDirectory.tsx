import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/useAuth";
import { directory, roles, type Account, type Change, type CollegeRow } from "../services/admin";
import { errorMessage } from "../services/management";
import { Badge, Confirm } from "./AdminTools";

function AccountRow({ account, onChange }: { account: Account; onChange: (change: Change) => void }) {
  const { user } = useAuth();
  const [selected, setSelected] = useState("");
  const self = account.id === user?.userId;
  const grant = !account.roles.some(r => r === selected);
  const base = "/admin/users/" + account.id;
  const title = (account.active ? "Deactivate " : "Activate ") + account.fullName;
  const roleTitle = (grant ? "Grant " : "Remove ") + selected.replaceAll("_", " ");
  return <article className="admin-row">
    <div>
      <h3>{account.fullName} {self && "(you)"}</h3>
      <p>{account.email}</p>
      <p>{account.roles.map(r => r.replaceAll("_", " ")).join(" · ") || "No roles assigned"}</p>
    </div>
    <div className="admin-controls">
      <strong>{account.active ? "Active" : "Inactive"}</strong>
      {!self && <>
        <button className={account.active ? "remove" : ""} onClick={() => onChange({
          title, description: account.email + ". Existing sessions will be revoked.",
          path: base + "/status", body: { active: !account.active }, destructive: account.active,
        })}>{account.active ? "Deactivate" : "Activate"}</button>
        <select value={selected} aria-label={"Role for " + account.email} onChange={e => setSelected(e.target.value)}>
          <option value="">Choose a role</option>
          {roles.map(role => {
            const assigned = account.roles.includes(role);
            const eligible = account.active && (role !== "STUDENT" || account.student)
              && (role !== "COLLEGE_REPRESENTATIVE" || account.eligibleRepresentative);
            return <option key={role} value={role} disabled={!assigned && !eligible}>
              {role.replaceAll("_", " ")}{assigned ? " (assigned)" : ""}
            </option>;
          })}
        </select>
        <button className="profile-button" disabled={!selected} onClick={() => onChange({
          title: roleTitle, description: account.email + ". This changes permissions and revokes all sessions."
            + (selected === "ADMIN" && grant ? " This grants full administrator access." : "")
            + (!grant && account.roles.length === 1 ? " This removes their only role and prevents sign-in." : ""),
          path: base + "/roles", body: { role: selected, grant }, destructive: !grant || selected === "ADMIN",
        })}>{grant ? "Grant role" : "Remove role"}</button>
      </>}
    </div>
  </article>;
}

export default function AdminDirectory({ mode }: { mode: "users" | "colleges" | "verification" }) {
  const users = mode === "users";
  const queue = mode === "verification";
  const [params, setParams] = useSearchParams();
  const [change, setChange] = useState<Change>();
  const [notice, setNotice] = useState("");
  const pendingReps = queue && params.get("queue") === "representatives";
  const page = Math.max(0, Number.parseInt(params.get("page") ?? "0", 10) || 0);
  const filters = new URLSearchParams({ page: String(page), size: "10", q: params.get("q") ?? "" });
  if (queue) {
    if (pendingReps) filters.set("pendingRepresentatives", "true");
    else filters.set("status", "PENDING");
  } else {
    for (const key of users ? ["active", "role"] : ["status"]) {
      if (params.get(key)) filters.set(key, params.get(key)!);
    }
  }
  const query = useQuery({
    queryKey: ["admin", mode, filters.toString()],
    queryFn: () => directory<Account | CollegeRow>(users ? "users" : "colleges", filters),
  });
  function update(key: string, value: string) {
    const next = new URLSearchParams(params);
    if (key !== "page") next.delete("page");
    if (value) next.set(key, value);
    else next.delete(key);
    setParams(next);
    setNotice("");
  }
  const result = query.data;
  return <section className="profile-panel admin-panel">
    <div className="profile-heading">
      <h2>{users ? "User management" : queue ? "Pending verification" : "College records"}</h2>
      {!users && <Link className="profile-button" to={queue ? "/admin/colleges" : "/admin/colleges/verification"}>
        {queue ? "College records" : "Pending requests"}
      </Link>}
    </div>
    {queue && <div className="profile-actions admin-tabs">
      <button aria-pressed={!pendingReps} onClick={() => update("queue", "")}>Colleges</button>
      <button aria-pressed={pendingReps} onClick={() => update("queue", "representatives")}>Representatives</button>
    </div>}
    <div className="admin-filters">
      <form onSubmit={e => {
        e.preventDefault();
        update("q", String(new FormData(e.currentTarget).get("q")).trim());
      }}>
        <input type="search" aria-label="Search" placeholder={users ? "Name or email" : "College, city or email"}
          name="q" key={params.get("q") ?? ""} maxLength={255} defaultValue={params.get("q") ?? ""} />
        <button className="profile-button">Search</button>
      </form>
      {users && <>
        <select aria-label="Filter role" value={params.get("role") ?? ""} onChange={e => update("role", e.target.value)}>
          <option value="">All roles</option>
          {roles.map(r => <option key={r} value={r}>{r.replaceAll("_", " ")}</option>)}
        </select>
        <select aria-label="Filter account status" value={params.get("active") ?? ""} onChange={e => update("active", e.target.value)}>
          <option value="">All accounts</option><option value="true">Active</option><option value="false">Inactive</option>
        </select>
      </>}
      {mode === "colleges" && <select aria-label="Verification status" value={params.get("status") ?? ""}
        onChange={e => update("status", e.target.value)}>
        <option value="">All statuses</option><option value="PENDING">Pending</option>
        <option value="VERIFIED">Approved</option><option value="REJECTED">Rejected</option>
      </select>}
    </div>
    {notice && <p role="status">{notice}</p>}
    {query.isPending ? <p role="status">Loading records…</p> : query.isError ?
      <p role="alert">{errorMessage(query.error)} <button onClick={() => query.refetch()}>Retry</button></p>
      : result && <>
        {!result.content.length && <p>No matching records.</p>}
        {result.content.map(row => "roles" in row ?
          <AccountRow key={row.id + row.roles.join() + row.active} account={row} onChange={setChange} /> :
          <article key={row.id} className="admin-row">
            <div><h3>{row.name}</h3><p>{[row.city, row.email].filter(Boolean).join(" · ")}</p>
              <p>{row.pendingRepresentatives} pending representative requests</p></div>
            <div className="profile-actions">
              <Badge status={row.verificationStatus} />
              <Link className="profile-button" to={"/admin/colleges/" + row.id}>View details</Link>
            </div>
          </article>)}
        <div className="profile-actions admin-pagination">
          <span>{result.totalElements} records · Page {page + 1} of {Math.max(1, result.totalPages)}</span>
          <button disabled={page === 0} onClick={() => update("page", String(page - 1))}>Previous</button>
          <button disabled={page + 1 >= result.totalPages} onClick={() => update("page", String(page + 1))}>Next</button>
        </div>
      </>}
    {change && <Confirm change={change} close={saved => {
      setChange(undefined);
      if (saved) setNotice("Account updated. Existing sessions were revoked.");
    }} />}
  </section>;
}
