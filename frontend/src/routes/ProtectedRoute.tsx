import { Navigate, Outlet } from "react-router-dom";
import type { UserRole } from "../types/auth";

interface ProtectedRouteProps {
  allowedRoles: UserRole[];
}

const roleDashboard: Record<UserRole, string> = {
  student: "/student/dashboard",
  organizer: "/organizer/dashboard",
  college: "/college/dashboard",
  jury: "/jury/dashboard",
  admin: "/admin/dashboard",
};

function ProtectedRoute({ allowedRoles }: ProtectedRouteProps) {
  const token = localStorage.getItem("hacktrack-token");
  const role = localStorage.getItem("hacktrack-role") as UserRole | null;

  if (!token || !role) {
    return <Navigate to="/login" replace />;
  }

  if (!Object.hasOwn(roleDashboard, role)) {
    return <Navigate to="/login" replace />;
  }

  if (!allowedRoles.includes(role)) {
    return <Navigate to={roleDashboard[role]} replace />;
  }

  return <Outlet />;
}

export default ProtectedRoute;
