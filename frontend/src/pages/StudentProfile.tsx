import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/useAuth";
import { errorMessage, loadProfile, saveStudent } from "../services/management";
import { CollegePicker, Status } from "./ProfileFields";
import "./Profiles.css";

export default function StudentProfile({ edit = false }: { edit?: boolean }) {
  const { user } = useAuth();
  const client = useQueryClient();
  const key = ["my-profile", user?.userId];
  const query = useQuery({ queryKey: key, queryFn: loadProfile });
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const profile = query.data;
  const student = profile?.student;
  if (query.isPending) return <p role="status">Loading profile…</p>;
  if (!profile || !student) return <p role="alert">Student profile unavailable. <button onClick={() => query.refetch()}>Retry</button></p>;

  return <section className="profile-panel">
    <div className="profile-heading">
      <div><h2>{edit ? "Edit profile" : profile.fullName}</h2><p>{profile.email}</p></div>
      {!edit && <Link className="profile-button" to="/student/profile/edit">Edit profile</Link>}
    </div>
    <label>Profile completion · {student.completeness}%
      <progress max="100" value={student.completeness} />
    </label>
    {!edit ? <>
      {location.state?.saved && <p role="status">Profile saved.</p>}
      <dl>
        <div><dt>Phone</dt><dd>{profile.phoneNumber || "Not provided"}</dd></div>
        <div><dt>Student verification</dt><dd><Status value={student.verificationStatus} /></dd></div>
        <div><dt>College</dt><dd>{student.collegeName} <Status value={student.collegeStatus} /></dd></div>
        <div><dt>Department</dt><dd>{student.departmentName || "Not selected"}</dd></div>
        <div><dt>Roll number</dt><dd>{student.rollNumber}</dd></div>
        <div><dt>Course</dt><dd>{student.course || "Not provided"}</dd></div>
        <div><dt>Graduation year</dt><dd>{student.graduationYear ?? "Not provided"}</dd></div>
      </dl>
    </> : <form onSubmit={async event => {
      event.preventDefault();
      setPending(true);
      setError("");
      try {
        const saved = await saveStudent(event.currentTarget);
        client.setQueryData(key, saved);
        navigate("/student/profile", { replace: true, state: { saved: true } });
      } catch (e) { setError(errorMessage(e)); } finally { setPending(false); }
    }}>
      <p>Changing your college, department or roll number requires verification again.</p>
      <fieldset disabled={pending}>
        <label>Full name<input name="fullName" required maxLength={150} defaultValue={profile.fullName} /></label>
        <label>Phone<input name="phoneNumber" type="tel" maxLength={20} defaultValue={profile.phoneNumber ?? ""} /></label>
        <CollegePicker initial={student.collegeId} department={student.departmentId} academic />
        <label>Roll number<input name="rollNumber" required maxLength={50} defaultValue={student.rollNumber} /></label>
        <label>Course<input name="course" maxLength={100} defaultValue={student.course ?? ""} /></label>
        <label>Graduation year<input name="graduationYear" type="number" min={2000} max={2100} defaultValue={student.graduationYear ?? ""} /></label>
      </fieldset>
      {error && <p role="alert">{error}</p>}
      <div className="profile-actions"><button className="profile-button" disabled={pending}>{pending ? "Saving…" : "Save changes"}</button>
        <Link to="/student/profile">Cancel</Link></div>
    </form>}
  </section>;
}
