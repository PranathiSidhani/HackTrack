import {
  ArrowRight,
  GraduationCap,
  CalendarDays,
  School,
  ClipboardCheck,
  ShieldCheck,
  Code2,
} from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import ThemeToggle from "../../components/common/ThemeToggle";
import type { UserRole } from "../../types/auth";
import "./RoleSelection.css";

const roles: {
  role: UserRole;
  title: string;
  description: string;
  icon: typeof GraduationCap;
}[] = [
  {
    role: "student",
    title: "Student",
    description: "Discover hackathons, build teams and track achievements.",
    icon: GraduationCap,
  },
  {
    role: "organizer",
    title: "Organizer",
    description: "Create hackathons and manage registrations and events.",
    icon: CalendarDays,
  },
  {
    role: "college",
    title: "College Representative",
    description: "Track students and their verified hackathon participation.",
    icon: School,
  },
  {
    role: "jury",
    title: "Jury Member",
    description: "Evaluate projects and manage assigned assessments.",
    icon: ClipboardCheck,
  },
  {
    role: "admin",
    title: "Administrator",
    description: "Manage users, institutions and platform operations.",
    icon: ShieldCheck,
  },
];

export default function RoleSelection() {
  const navigate = useNavigate();

  return (
    <main className="role-screen">
      <header className="role-header">
        <Link to="/" className="role-logo">
          <span>
            <Code2 size={21} />
          </span>
          HackTrack
        </Link>
        <ThemeToggle />
      </header>

      <section className="role-content">
        <div className="role-heading">
          <span className="role-eyebrow">WELCOME TO HACKTRACK</span>
          <h1>How would you like to continue?</h1>
          <p>
            Select your account type to continue to the appropriate sign-in
            page.
          </p>
        </div>

        <div className="role-grid">
          {roles.map(({ role, title, description, icon: Icon }) => (
            <button
              type="button"
              className="role-card"
              key={role}
              onClick={() => navigate(`/login?portal=${role}`)}
            >
              <span className="role-icon">
                <Icon size={25} />
              </span>

              <span className="role-card-content">
                <strong>{title}</strong>
                <small>{description}</small>
              </span>

              <ArrowRight className="role-arrow" size={19} />
            </button>
          ))}
        </div>

        <p className="role-footer">
          Are you new to HackTrack?{" "}
          <Link to="/register">Create a student account</Link>
        </p>
      </section>
    </main>
  );
}
