import { Navigate } from "react-router-dom";
import type { UserRole } from "../types/auth";

const roleDashboard: Record<UserRole, string> = {
  student: "/student/dashboard",
  organizer: "/organizer/dashboard",
  college: "/college/dashboard",
  jury: "/jury/dashboard",
  admin: "/admin/dashboard",
};

function RoleRedirect() {
  const token = localStorage.getItem("hacktrack-token");
  const role = localStorage.getItem("hacktrack-role") as UserRole | null;

  if (!token || !role || !Object.hasOwn(roleDashboard, role)) {
    return <Navigate to="/login" replace />;
  }

  return <Navigate to={roleDashboard[role]} replace />;
}

export default RoleRedirect;
