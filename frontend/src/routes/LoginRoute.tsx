import { useSearchParams } from "react-router-dom";
import AuthPage from "../pages/auth/AuthPage";
import RoleSelection from "../pages/auth/RoleSelection";
import type { UserRole } from "../types/auth";

const validRoles: UserRole[] = [
  "student",
  "organizer",
  "college",
  "jury",
  "admin",
];

export default function LoginRoute() {
  const [searchParams] = useSearchParams();
  const portal = searchParams.get("portal");

  // No portal selected: show the role-selection screen.
  if (!portal) {
    return <RoleSelection />;
  }

  // Invalid portal value: return to role selection.
  if (!validRoles.includes(portal as UserRole)) {
    return <RoleSelection />;
  }

  return <AuthPage key={portal} portal={portal as UserRole} />;
}
