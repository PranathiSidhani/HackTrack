import { createContext, useContext } from "react";
import type { signIn, signOut } from "../services/api";
import type { Profile } from "../types/auth";

interface Auth {
  user: Profile | null;
  notice: string;
  login: typeof signIn;
  logout: typeof signOut;
  signingOut: boolean;
}

export const AuthContext = createContext<Auth | null>(null);

export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error("Missing AuthProvider");
  return auth;
}
