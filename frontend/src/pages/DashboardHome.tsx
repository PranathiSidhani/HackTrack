import "./DashboardHome.css";
import {
  CalendarDays,
  Users,
  Trophy,
  ClipboardCheck,
  ArrowUpRight,
} from "lucide-react";
import type { UserRole } from "../types/auth";

interface DashboardHomeProps {
  role: UserRole;
}

const dashboardContent: Record<
  UserRole,
  {
    heading: string;
    description: string;
    stats: { label: string; value: string; icon: typeof CalendarDays }[];
  }
> = {
  student: {
    heading: "Welcome to your Student Dashboard",
    description:
      "Discover hackathons, manage your teams and track your achievements.",
    stats: [
      { label: "Registrations", value: "0", icon: CalendarDays },
      { label: "My Teams", value: "0", icon: Users },
      { label: "Achievements", value: "0", icon: Trophy },
    ],
  },
  organizer: {
    heading: "Welcome to your Organizer Dashboard",
    description:
      "Manage your hackathons, participants, evaluations and results.",
    stats: [
      { label: "Hackathons", value: "0", icon: CalendarDays },
      { label: "Registered Teams", value: "0", icon: Users },
      { label: "Completed Events", value: "0", icon: Trophy },
    ],
  },
  college: {
    heading: "Welcome to your College Dashboard",
    description:
      "Track your students' hackathon participation and achievements.",
    stats: [
      { label: "Students", value: "0", icon: Users },
      { label: "Participations", value: "0", icon: CalendarDays },
      { label: "Achievements", value: "0", icon: Trophy },
    ],
  },
  jury: {
    heading: "Welcome to your Jury Dashboard",
    description: "Review assigned submissions and manage your evaluations.",
    stats: [
      { label: "Assigned Events", value: "0", icon: CalendarDays },
      { label: "Pending Evaluations", value: "0", icon: ClipboardCheck },
      { label: "Completed Evaluations", value: "0", icon: Trophy },
    ],
  },
  admin: {
    heading: "Welcome to your Admin Dashboard",
    description:
      "Monitor users, colleges and hackathon activities across HackTrack.",
    stats: [
      { label: "Total Users", value: "0", icon: Users },
      { label: "Hackathons", value: "0", icon: CalendarDays },
      { label: "Verifications", value: "0", icon: ClipboardCheck },
    ],
  },
};

function DashboardHome({ role }: DashboardHomeProps) {
  const content = dashboardContent[role];

  return (
    <div className="dashboard-home">
      <section className="dashboard-welcome">
        <div>
          <p className="dashboard-eyebrow">OVERVIEW</p>
          <h2>{content.heading}</h2>
          <p>{content.description}</p>
        </div>
      </section>

      <section className="dashboard-stats">
        {content.stats.map((stat) => {
          const Icon = stat.icon;

          return (
            <article className="dashboard-stat-card" key={stat.label}>
              <div className="dashboard-stat-top">
                <span>{stat.label}</span>
                <div className="dashboard-stat-icon">
                  <Icon size={20} />
                </div>
              </div>

              <strong>{stat.value}</strong>
              <span className="dashboard-stat-caption">
                <ArrowUpRight size={14} />
                Data will appear when connected
              </span>
            </article>
          );
        })}
      </section>

      <section className="dashboard-activity">
        <div>
          <h3>Recent Activity</h3>
          <p>Your recent updates and activities will appear here.</p>
        </div>

        <div className="dashboard-empty-state">
          <CalendarDays size={30} />
          <strong>No activity yet</strong>
          <span>Activity will appear here as you use HackTrack.</span>
        </div>
      </section>
    </div>
  );
}

export default DashboardHome;
