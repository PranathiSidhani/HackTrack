import { NavLink } from "react-router-dom";
import {
  LayoutDashboard,
  UserRound,
  Building2,
  Search,
  Users,
  Mail,
  FileText,
  Ticket,
  CreditCard,
  Trophy,
  CalendarDays,
  ClipboardCheck,
  ClipboardList,
  Settings,
  BarChart3,
  ShieldCheck,
  GraduationCap,
  Bell,
  type LucideIcon,
} from "lucide-react";
import "./Sidebar.css";

type UserRole = "student" | "organizer" | "college" | "jury" | "admin";

interface SidebarProps {
  role: UserRole;
}

interface NavigationItem {
  label: string;
  path: string;
  icon: LucideIcon;
}

const navigation: Record<UserRole, NavigationItem[]> = {
  student: [
    { label: "Dashboard", path: "/student/dashboard", icon: LayoutDashboard },
    { label: "Explore Hackathons", path: "/hackathons", icon: Search },
    {
      label: "My Registrations",
      path: "/student/registrations",
      icon: CalendarDays,
    },
    { label: "My Teams", path: "/student/teams", icon: Users },
    { label: "Invitations", path: "/student/invitations", icon: Mail },
    { label: "Submissions", path: "/student/submissions", icon: FileText },
    { label: "My Tickets", path: "/student/tickets", icon: Ticket },
    { label: "Payments", path: "/student/payments", icon: CreditCard },
    { label: "Achievements", path: "/student/achievements", icon: Trophy },
    { label: "My Profile", path: "/student/profile", icon: UserRound },
  ],

  organizer: [
    { label: "Dashboard", path: "/organizer/dashboard", icon: LayoutDashboard },
    {
      label: "My Hackathons",
      path: "/organizer/hackathons",
      icon: CalendarDays,
    },
    {
      label: "Registered Teams",
      path: "/organizer/hackathons/teams",
      icon: Users,
    },
    { label: "Payments", path: "/organizer/payments", icon: CreditCard },
    {
      label: "Attendance",
      path: "/organizer/attendance",
      icon: ClipboardCheck,
    },
    { label: "Submissions", path: "/organizer/submissions", icon: FileText },
    { label: "Jury Management", path: "/organizer/jury", icon: GraduationCap },
    { label: "Evaluation", path: "/organizer/evaluation", icon: ClipboardList },
    { label: "Results", path: "/organizer/results", icon: Trophy },
    { label: "Reports", path: "/organizer/reports", icon: BarChart3 },
  ],

  college: [
    { label: "Dashboard", path: "/college/dashboard", icon: LayoutDashboard },
    { label: "College Profile", path: "/college/profile", icon: Building2 },
    { label: "Students", path: "/college/students", icon: GraduationCap },
    { label: "Participation", path: "/college/participation", icon: Users },
    { label: "Attendance", path: "/college/attendance", icon: ClipboardCheck },
    {
      label: "Organizer Applications",
      path: "/college/organizer-applications",
      icon: ClipboardList,
    },
    { label: "Achievements", path: "/college/achievements", icon: Trophy },
    { label: "Reports", path: "/college/reports", icon: BarChart3 },
  ],

  jury: [
    { label: "Dashboard", path: "/jury/dashboard", icon: LayoutDashboard },
    {
      label: "Assigned Hackathons",
      path: "/jury/hackathons",
      icon: CalendarDays,
    },
    { label: "Submissions", path: "/jury/submissions", icon: FileText },
    { label: "Evaluations", path: "/jury/evaluations", icon: ClipboardList },
    { label: "Results", path: "/jury/results", icon: Trophy },
  ],

  admin: [
    { label: "Dashboard", path: "/admin/dashboard", icon: LayoutDashboard },
    { label: "Users", path: "/admin/users", icon: Users },
    { label: "Colleges", path: "/admin/colleges", icon: Building2 },
    { label: "Hackathons", path: "/admin/hackathons", icon: CalendarDays },
    {
      label: "Verification",
      path: "/admin/colleges/verification",
      icon: ShieldCheck,
    },
    {
      label: "Organizer Approvals",
      path: "/admin/organizer-applications",
      icon: ShieldCheck,
    },
    { label: "Analytics", path: "/admin/analytics", icon: BarChart3 },
    { label: "Notifications", path: "/admin/notifications", icon: Bell },
    { label: "Settings", path: "/admin/settings", icon: Settings },
  ],
};

const roleLabels: Record<UserRole, string> = {
  student: "Student Portal",
  organizer: "Organizer Portal",
  college: "College Portal",
  jury: "Jury Portal",
  admin: "Admin Portal",
};

function Sidebar({ role }: SidebarProps) {
  return (
    <aside className="sidebar">
      <div className="sidebar-brand">
        <div className="sidebar-logo">H</div>
        <div>
          <h2>HackTrack</h2>
          <span>{roleLabels[role]}</span>
        </div>
      </div>

      <div className="sidebar-section-label">MENU</div>

      <nav className="sidebar-navigation" aria-label="Main navigation">
        {navigation[role].map((item) => {
          const Icon = item.icon;

          return (
            <NavLink
              key={item.path}
              to={item.path}
              end
              className={({ isActive }) =>
                `sidebar-link ${isActive ? "active" : ""}`
              }
            >
              <Icon size={19} strokeWidth={1.8} />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <div className="sidebar-footer">
        <p>HackTrack</p>
        <span>One Platform. Every Hackathon.</span>
      </div>
    </aside>
  );
}

export default Sidebar;
