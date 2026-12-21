import { useEffect, useState, type ReactNode } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { onSessionChange, signIn, signOut } from "../services/api";
import type { Profile } from "../types/auth";

import { AuthContext } from "./useAuth";

export function AuthProvider({ children }: { children: ReactNode }) {
  const client = useQueryClient();
  const [user, setUser] = useState<Profile | null>(null);
  const [notice, setNotice] = useState("");
  const [signingOut, setSigningOut] = useState(false);

  useEffect(() => {
    localStorage.removeItem("hacktrack-token");
    localStorage.removeItem("hacktrack-role");
    return onSessionChange((profile, message) => {
      if (!profile) client.clear();
      setUser(profile);
      setNotice(message);
    });
  }, [client]);

  async function logout() {
    setSigningOut(true);
    try { await signOut(); } finally { setSigningOut(false); }
  }

  return (
    <AuthContext.Provider value={{ user, notice, login: signIn, logout, signingOut }}>
      {children}
    </AuthContext.Provider>
  );
}
