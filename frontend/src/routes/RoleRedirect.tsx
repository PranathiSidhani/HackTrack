import { Navigate } from "react-router-dom";
import { useAuth } from "../context/useAuth";
import { dashboards } from "../types/auth";

export default function RoleRedirect() {
  const { user } = useAuth();
  return <Navigate to={user ? dashboards[user.role] : "/login"} replace />;
}
