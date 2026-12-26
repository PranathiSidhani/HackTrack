import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useForm, useWatch } from "react-hook-form";
import { useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import {
  ArrowRight,
  Eye,
  EyeOff,
  LoaderCircle,
  ShieldAlert,
} from "lucide-react";
import ThemeToggle from "../../components/common/ThemeToggle";
import { useAuth } from "../../context/useAuth";
import { colleges, registerStudent } from "../../services/api";
import type { UserRole } from "../../types/auth";
import RoleRedirect from "../../routes/RoleRedirect";
import "./AuthPage.css";

type Fields = {
  fullName: string;
  email: string;
  password: string;
  collegeId: string;
  departmentId: string;
  rollNumber: string;
};

const roleNames: Record<UserRole, string> = {
  student: "Student",
  organizer: "Organizer",
  college: "College Representative",
  jury: "Jury Member",
  admin: "Administrator",
};

export default function AuthPage({
  signup = false,
  portal = "student",
}: {
  signup?: boolean;
  portal?: UserRole;
}) {
  const { login, user, notice, logout, signingOut } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [visible, setVisible] = useState(false);

  const {
    register,
    control,
    setValue,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<Fields>();

  const lookup = useQuery({
    queryKey: ["verified-colleges"],
    queryFn: colleges,
    enabled: signup,
  });

  const selected = useWatch({ control, name: "collegeId" });
  const departments =
    lookup.data?.find((c) => c.id === selected)?.departments ?? [];

  const message = location.state?.passwordChanged
    ? "Password updated. Sign in with your new password."
    : location.state?.registered
      ? "Account created. Sign in to continue."
      : notice;

  async function returnToPortals() {
    await logout();
    navigate("/login", { replace: true });
  }

  // A backend-authenticated profile must match the selected portal.
  if (user) {
    if (!signup && user.role !== portal) {
      return (
        <main className="auth-screen">
          <header>
            <Link to="/" className="auth-logo">
              <span>H</span>HackTrack
            </Link>
            <ThemeToggle />
          </header>

          <section className="auth-card">
            <div style={{ textAlign: "center", marginBottom: 20 }}>
              <ShieldAlert size={42} color="var(--color-error)" />
            </div>

            <h1>Portal access denied</h1>
            <p>
              You selected the {roleNames[portal]} portal, but your account is
              registered as {roleNames[user.role]}.
            </p>

            <p>Sign out and select the correct portal to continue.</p>

            <button
              className="auth-submit"
              type="button"
              disabled={signingOut}
              onClick={returnToPortals}
            >
              {signingOut ? "Signing out..." : "Sign out and return"}
              <ArrowRight size={18} />
            </button>
          </section>
        </main>
      );
    }

    return <RoleRedirect />;
  }

  async function submit(fields: Fields) {
    try {
      if (signup) {
        const { departmentId, ...required } = fields;

        await registerStudent(departmentId ? fields : required);

        navigate("/login?portal=student", {
          replace: true,
          state: { registered: true },
        });
      } else {
        await login(fields.email, fields.password);
      }
    } catch (error) {
      const response = isAxiosError(error) ? error.response : undefined;

      const status = response?.status;
      const fieldError = Object.values(response?.data?.errors ?? {})[0];

      const errorMessage =
        status === 401
          ? "Email or password is incorrect."
          : status === 409
            ? "Email or college roll number already registered. Check your details or sign in."
            : status === 400
              ? String(
                  fieldError ||
                    response?.data?.message ||
                    "Check your details.",
                )
              : status === 403
                ? "Access denied. Check your account permissions."
                : "Couldn't reach the service. Please try again.";

      setError("root", { message: errorMessage });
    }
  }

  function feedback(field: keyof Fields) {
    return errors[field] && <small role="alert">{errors[field].message}</small>;
  }

  return (
    <main className="auth-screen">
      <header>
        <Link to="/" className="auth-logo">
          <span>H</span>HackTrack
        </Link>
        <ThemeToggle />
      </header>

      <section className={signup ? "auth-card signup" : "auth-card"}>
        <h1>
          {signup ? "Create a student account" : `${roleNames[portal]} Sign In`}
        </h1>

        <p>
          {signup
            ? "Use your college details to register."
            : `Sign in to your ${roleNames[portal]} account.`}
        </p>

        {!signup && message && !errors.root && (
          <div className="auth-notice" role="status">
            {message}
          </div>
        )}

        <form onSubmit={handleSubmit(submit)} noValidate>
          <fieldset disabled={isSubmitting}>
            {signup && (
              <label>
                Full name
                <input
                  autoComplete="name"
                  maxLength={150}
                  {...register("fullName", {
                    setValueAs: (value) => value.trim(),
                    required: "Enter your name.",
                  })}
                />
                {feedback("fullName")}
              </label>
            )}

            <label>
              Email address
              <input
                type="email"
                autoComplete="username"
                maxLength={255}
                {...register("email", {
                  required: "Enter your email.",
                  setValueAs: (value) => value.trim(),
                  pattern: {
                    value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
                    message: "Enter a valid email.",
                  },
                })}
              />
              {feedback("email")}
            </label>

            {signup && (
              <>
                <label className="wide">
                  College
                  <select
                    {...register("collegeId", {
                      required: "Choose your college.",
                      onChange: () => setValue("departmentId", ""),
                    })}
                    disabled={!lookup.data?.length}
                  >
                    <option value="">
                      {lookup.isPending
                        ? "Loading colleges..."
                        : "Choose a verified college"}
                    </option>
                    {lookup.data?.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                  {feedback("collegeId")}
                </label>

                {(lookup.isError || lookup.data?.length === 0) && (
                  <div role="alert" className="wide">
                    {lookup.isError
                      ? "Unable to load colleges."
                      : "No verified colleges available."}{" "}
                    <button type="button" onClick={() => lookup.refetch()}>
                      Retry
                    </button>
                  </div>
                )}

                <label>
                  Department (optional)
                  <select
                    {...register("departmentId")}
                    disabled={!departments.length}
                  >
                    <option value="">
                      {selected ? "Select department" : "Choose college first"}
                    </option>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name}
                      </option>
                    ))}
                  </select>
                </label>

                <label>
                  Roll number
                  <input
                    maxLength={50}
                    {...register("rollNumber", {
                      required: "Enter your roll number.",
                      setValueAs: (value) => value.trim(),
                    })}
                  />
                  {feedback("rollNumber")}
                </label>
              </>
            )}

            <div className="wide">
              <label htmlFor="auth-password">Password</label>

              <div className="auth-password">
                <input
                  id="auth-password"
                  type={visible ? "text" : "password"}
                  autoComplete={signup ? "new-password" : "current-password"}
                  {...register("password", {
                    required: "Enter your password.",
                    validate: (value) => {
                      if (!value.trim()) {
                        return "Enter your password.";
                      }

                      if (signup && value.length < 12) {
                        return "Use at least 12 characters.";
                      }

                      return (
                        new TextEncoder().encode(value).length <= 72 ||
                        "Password exceeds 72 bytes."
                      );
                    },
                  })}
                />

                <button
                  type="button"
                  aria-label={visible ? "Hide password" : "Show password"}
                  onClick={() => setVisible(!visible)}
                >
                  {visible ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>

              {signup && !errors.password && (
                <small>Use at least 12 characters.</small>
              )}

              {feedback("password")}

              {!signup && (
                <Link className="auth-forgot" to="/forgot-password">
                  Forgot password?
                </Link>
              )}
            </div>
          </fieldset>

          {errors.root && <p role="alert">{errors.root.message}</p>}

          <button
            className="auth-submit"
            disabled={isSubmitting || (signup && !lookup.data?.length)}
          >
            {isSubmitting ? (
              <>
                <LoaderCircle className="animate-spin" size={18} />
                Please wait...
              </>
            ) : (
              <>
                {signup ? "Create account" : "Sign in"}
                <ArrowRight size={18} />
              </>
            )}
          </button>
        </form>

        {/* {signup ? (
          <footer>
            Already registered? <Link to="/login?portal=student">Sign in</Link>
          </footer>
        ) : portal === "student" ? (
          <footer>
            New to HackTrack?{" "}
            <Link to="/register">Create a student account</Link>
          </footer>
        ) : (
          <footer>
            <Link to="/login">Choose another portal</Link>
          </footer>
        )} */}

        {signup ? (
          <footer>
            Already registered? <Link to="/login?portal=student">Sign in</Link>
          </footer>
        ) : portal === "student" ? (
          <footer>
            New to HackTrack?{" "}
            <Link to="/register">Create a student account</Link>
          </footer>
        ) : portal === "organizer" ? (
          <footer>
            New to HackTrack?{" "}
            <Link to="/organizer/apply">Create an organizer account</Link>
          </footer>
        ) : (
          <footer>
            <Link to="/login">Choose another portal</Link>
          </footer>
        )}

        <footer>
          <Link to="/college/request">College representative access</Link>
        </footer>
      </section>
    </main>
  );
}
