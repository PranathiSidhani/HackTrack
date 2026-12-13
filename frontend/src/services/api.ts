import axios from "axios";
import { dashboards, type Profile, type CollegeOption } from "../types/auth";

interface Result<T> { data: T }
interface Tokens {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: Profile;
}

const options = {
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api/v1",
  timeout: 15000,
  allowAbsoluteUrls: false,
};
const guest = axios.create(options);
const api = axios.create(options);

export async function colleges() {
  return (await guest.get<Result<CollegeOption[]>>("/colleges")).data.data;
}

export async function registerStudent(fields: Record<string, string>) {
  await guest.post("/auth/register", fields);
}

// A session object belongs to exactly one login. Late responses cannot revive it.
declare module "axios" {
  interface InternalAxiosRequestConfig {
    loginId?: number;
    retried?: boolean;
  }
}

let loginSequence = 0;
type Session = { id: number; tokens: Tokens; timer?: number; refreshing?: Promise<void> };
let session: Session | undefined;
type Listener = (user: Profile | null, notice: string) => void;
let notify: Listener = () => {};

export function onSessionChange(listener: Listener) {
  notify = listener;
  return () => { notify = () => {}; };
}

function end(current: Session, message: string) {
  if (session !== current) return;
  window.clearTimeout(current.timer);
  session = undefined;
  notify(null, message);
}

function schedule(current: Session) {
  window.clearTimeout(current.timer);
  current.timer = window.setTimeout(() => {
    void refresh(current).catch(() => {}); // refresh already notified the provider
  }, Math.max(1, current.tokens.expiresIn - 60) * 1000);
}

function refresh(current: Session) {
  current.refreshing ??= guest.post<Result<Tokens>>("/auth/refresh", {
    refreshToken: current.tokens.refreshToken,
  }).then(({ data }) => {
    if (session !== current) return;
    if (!Object.hasOwn(dashboards, data.data.user.role)) throw new Error("Invalid role");
    current.tokens = data.data;
    schedule(current);
    notify(current.tokens.user, "");
  }).catch((error) => {
    end(current, "Your session ended. Please sign in again.");
    throw error;
  }).finally(() => { current.refreshing = undefined; });
  return current.refreshing;
}

api.interceptors.request.use((config) => {
  if (config.loginId !== undefined && config.loginId !== session?.id) {
    throw new Error("Session changed");
  }
  if (session) {
    config.loginId = session.id;
    config.headers.Authorization = "Bearer " + session.tokens.accessToken;
  }
  return config;
});

api.interceptors.response.use(undefined, async (error) => {
  const config = error.config;
  const current = session;
  if (!current || config?.loginId !== current.id || error.response?.status !== 401) throw error;
  if (config.retried) {
    end(current, "Your session ended. Please sign in again.");
    throw error;
  }
  config.retried = true;
  if (config.headers.Authorization === "Bearer " + current.tokens.accessToken) {
    await refresh(current);
  }
  if (current !== session) throw error;
  return api.request(config);
});

export async function signIn(email: string, password: string) {
  const { data } = await guest.post<Result<Tokens>>("/auth/login", { email, password });
  const current: Session = { id: ++loginSequence, tokens: data.data };
  session = current;
  try {
    const response = await api.get<Result<Profile>>("/users/me");
    const user = response.data.data;
    if (!Object.hasOwn(dashboards, user.role) || current !== session) throw new Error("Invalid session");
    schedule(current);
    notify(user, "");
  } catch (error) {
    end(current, "");
    throw error;
  }
}

export async function signOut() {
  const current = session;
  if (!current) return;
  try {
    await api.post("/auth/logout");
    end(current, "You’ve signed out.");
  } catch {
    end(current, "Signed out on this device. Server logout could not be confirmed.");
  }
}

export async function requestPasswordReset(email: string) {
  await guest.post("/auth/forgot-password", { email });
}

export async function resetPassword(token: string, newPassword: string) {
  await guest.post("/auth/reset-password", { token, newPassword });
  if (session) end(session, "");
}

export async function updateProfile(fields: Record<string, unknown>) {
  const current = session;
  const { data } = await api.put<Result<Profile>>("/users/me", fields);
  if (!current || session !== current) throw new Error("Session changed");
  current.tokens.user = data.data;
  notify(data.data, "");
  return data.data;
}

export default api;
