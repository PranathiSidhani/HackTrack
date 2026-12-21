import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Users, Clock, Calendar, Trophy } from "lucide-react";
import { useAuth } from "../context/useAuth";
import api from "../services/api";
import { errorMessage } from "../services/management";
import "./DashboardHome.css";
import "./Profiles.css";
import "./Admin.css";

type Summary = {
  college: string;
  counts: { total: number; verified: number; pending: number; rejected: number };
  participation: { students: number; teams: number; events: number };
  departments: { id: string | null; name: string; verified: number; pending: number }[];
};
type Entry = { id: string; fullName: string; rollNumber: string | null; department: string | null };
type Row = Entry & ({ revision: string } | {
  course: string | null; graduationYear: number | null; registrations: number;
}) | { id: string; title: string; startDate: string; students: number; teams: number };
type Page = { content: Row[]; totalPages: number; totalElements: number };

function useSummary() {
  const { user } = useAuth();
  return useQuery<Summary>({
    queryKey: ["college-directory", user?.userId, "summary"],
    queryFn: async () => (await api.get("/colleges/me/dashboard")).data.data,
    gcTime: 0,
  });
}

function Failure({ error, retry }: { error: unknown; retry: () => void }) {
  return <div role="alert">{errorMessage(error)} <button onClick={retry}>Retry</button></div>;
}

export default function CollegeDashboard() {
  const { data, error, refetch } = useSummary();
  if (error) return <Failure error={error} retry={refetch} />;
  if (!data) return <p role="status">Loading college…</p>;
  const { counts, participation } = data;
  const cards = [
    { label: "Verified students", value: counts.verified, icon: Users, to: "/college/students" },
    { label: "Pending reviews", value: counts.pending, icon: Clock, to: "/college/students?review=1" },
    { label: "Participants", value: participation.students, icon: Trophy, to: "/college/participation" },
    { label: "Hackathons", value: participation.events, icon: Calendar, to: "/college/participation" },
  ];
  return <div className="dashboard-home">
    <section className="dashboard-welcome"><div>
      <p className="dashboard-eyebrow">College overview</p>
      <h2>{data.college}</h2>
      <p>{counts.total} student profiles · {counts.rejected} rejected · {participation.teams} teams with confirmed registrations</p>
    </div></section>
    <section className="dashboard-stats">
      {cards.map(({ label, value, icon: Icon, to }) =>
        <article className="dashboard-stat-card" key={label}>
          <div className="dashboard-stat-top"><span>{label}</span><div className="dashboard-stat-icon"><Icon size={20} /></div></div>
          <strong>{value}</strong>
          <Link className="dashboard-stat-caption" to={to}>View {label.toLowerCase()} →</Link>
        </article>)}
    </section>
    <section className="profile-panel admin-panel">
      <h3>Students by department</h3>
      {!data.departments.length && <p>No departments yet.</p>}
      {data.departments.map(d => <div key={d.id ?? "none"} className="admin-row">
        <strong>{d.name}</strong><span>{d.verified} verified · {d.pending} pending</span>
      </div>)}
      <Link to="/college/departments">Manage departments →</Link>
    </section>
  </div>;
}

export function CollegeDirectory({ events = false }: { events?: boolean }) {
  const { user } = useAuth();
  const [params] = useSearchParams();
  const review = !events && params.get("review") === "1";
  return <Records key={String(review) + user?.userId} review={review} events={events} />;
}

function Records({ review, events }: { review: boolean; events: boolean }) {
  const { user } = useAuth();
  const client = useQueryClient();
  const summary = useSummary();
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState<Record<string, string>>({});
  const [notice, setNotice] = useState("");
  const path = events ? "participation" : review ? "student-requests" : "students";
  const prefix = ["college-directory", user?.userId];
  const list = useQuery<Page>({
    queryKey: [...prefix, path, filters, page],
    queryFn: async () => (await api.get("/colleges/me/" + path, {
      params: { ...filters, page, size: 10 },
    })).data.data,
    gcTime: 0,
  });
  const decision = useMutation({
    mutationFn: ({ id, revision, status }: { id: string; revision: string; status: "VERIFIED" | "REJECTED" }) =>
      api.patch("/students/" + id + "/verify", { revision, status }),
    onSuccess: (_, { status }) => {
      setNotice(status === "VERIFIED" ? "Student verified." : "Request rejected.");
      if (list.data?.content.length === 1 && page) setPage(page - 1);
    },
    onSettled: () => client.invalidateQueries({ queryKey: prefix }),
  });
  return <section className="profile-panel admin-panel">
    <div className="admin-row">
      <h2>{events ? "Event participation" : review ? "Pending requests" : "Verified students"}</h2>
      <Link to="/college/dashboard">College overview</Link>
    </div>
    {events ? <p>Verified students with confirmed registrations in published or completed hackathons.</p> : <>
      <div className="admin-tabs admin-controls">
        <Link to="/college/students" aria-current={!review ? "page" : undefined}>Directory</Link>
        <Link to="/college/students?review=1" aria-current={review ? "page" : undefined}>Pending ({summary.data?.counts.pending ?? "…"})</Link>
      </div>
      {summary.error && <Failure error={summary.error} retry={summary.refetch} />}
      <form className="admin-filters" onSubmit={e => {
        e.preventDefault();
        const values: Record<string, string> = {};
        new FormData(e.currentTarget).forEach((v, k) => { if (String(v).trim()) values[k] = String(v).trim(); });
        setFilters(values);
        setPage(0);
      }} onReset={() => { setPage(0); setFilters({}); }}>
        <input aria-label="Name or roll number" placeholder="Name or roll number" name="q" maxLength={150} />
        <select aria-label="Department" name="departmentId"><option value="">All departments</option>
          {summary.data?.departments.map(d => d.id && <option value={d.id} key={d.id}>{d.name}</option>)}
        </select>
        {!review && <input aria-label="Graduation year" type="number" name="graduationYear" min={2000} max={2100} placeholder="Graduation year" />}
        <button className="profile-button">Search</button><button type="reset">Clear</button>
      </form>
    </>}
    {notice && <p role="status">{notice}</p>}
    {decision.error && <p role="alert">{errorMessage(decision.error)}</p>}
    {list.isFetching && <p role="status">Loading…</p>}
    {list.error ? <Failure error={list.error} retry={list.refetch} /> : list.data && <>
      {!list.data.content.length && <p>No matching {events ? "events" : review ? "requests" : "students"}.</p>}
      {list.data.content.map(row => <article className="admin-row" key={row.id}>
        {"title" in row ? <>
          <div><strong>{row.title}</strong><p>{new Date(row.startDate).toLocaleDateString()}</p></div>
          <span>{row.students} students · {row.teams} teams</span>
        </> : <>
          <div><strong>{row.fullName}</strong>
            <p>{row.rollNumber || "No roll number"} · {row.department || "Unassigned"}</p>
          </div>
          {"revision" in row ? <div className="admin-controls">
            {(["VERIFIED", "REJECTED"] as const).map(status => {
              const action = status === "VERIFIED" ? "Verify" : "Reject";
              return <button key={status} className={status === "REJECTED" ? "remove" : "profile-button"}
                disabled={decision.isPending || list.isFetching} onClick={() => {
                  if (window.confirm(action + " " + row.fullName + " (" + (row.rollNumber || "no roll number") + ")?")) {
                    setNotice("");
                    decision.mutate({ id: row.id, revision: row.revision, status });
                  }
                }}>{action}</button>;
            })}
          </div> : <div>{[row.course, row.graduationYear].filter(Boolean).join(" · ")}
            <p>{row.registrations} confirmed registrations</p></div>}
        </>}
      </article>)}
      <div className="admin-pagination admin-controls">
        <span>{list.data.totalElements} results · Page {page + 1} of {Math.max(1, list.data.totalPages)}</span>
        <button disabled={!page || decision.isPending} onClick={() => setPage(page - 1)}>Previous</button>
        <button disabled={page + 1 >= list.data.totalPages || decision.isPending} onClick={() => setPage(page + 1)}>Next</button>
      </div>
    </>}
  </section>;
}
