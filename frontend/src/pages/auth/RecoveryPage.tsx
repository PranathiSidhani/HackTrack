import { useLayoutEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { isAxiosError } from "axios";
import { ArrowRight, LoaderCircle } from "lucide-react";
import ThemeToggle from "../../components/common/ThemeToggle";
import { requestPasswordReset, resetPassword } from "../../services/api";
import "./AuthPage.css";

type Fields = { email: string; password: string; confirmation: string };

export default function RecoveryPage({ reset = false }: { reset?: boolean }) {
  const navigate = useNavigate();
  const [sent, setSent] = useState(false);
  const [token] = useState(() => new URLSearchParams(window.location.hash.slice(1)).get("token") ?? "");
  const { register, handleSubmit, getValues, setError, formState: { errors, isSubmitting } } =
    useForm<Fields>();

  useLayoutEffect(() => {
    if (reset && window.location.hash) {
      window.history.replaceState(window.history.state, "", window.location.pathname);
    }
  }, [reset]);

  async function submit(values: Fields) {
    try {
      if (reset) {
        await resetPassword(token, values.password);
        navigate("/login", { replace: true, state: { passwordChanged: true } });
      } else {
        await requestPasswordReset(values.email.trim());
        setSent(true);
      }
    } catch (error) {
      const status = isAxiosError(error) ? error.response?.status : undefined;
      const message = status === 429 ? "Too many attempts. Try again in 15 minutes."
        : status === 400 && reset ? "This link is invalid or expired. Request a new link."
        : status === 400 ? "Enter a valid email address."
        : "Password recovery is temporarily unavailable. Please try again later.";
      setError("root", { message });
    }
  }

  return (
    <main className="auth-screen">
      <header>
        <Link to="/" className="auth-logo"><span>H</span>HackTrack</Link>
        <ThemeToggle />
      </header>
      <section className="auth-card">
        <h1>{sent ? "Check your email" : reset ? "Set a new password" : "Forgot password?"}</h1>
        {sent ? (
          <p role="status">If an active account matches that email, a reset link will arrive shortly.
            Use the latest link within 15 minutes.</p>
        ) : reset && !/^[A-Za-z0-9_-]{43}$/.test(token) ? (
          <p role="alert">Open the full link from your email or request a new one.</p>
        ) : (
          <>
            <p>{reset ? "Choose a password with at least 12 characters."
              : "Enter your account email to request a one-time reset link."}</p>
            <form onSubmit={handleSubmit(submit)} noValidate>
              <fieldset disabled={isSubmitting}>
                {reset ? (
                  <>
                    <label>New password
                      <input type="password" autoComplete="new-password" {...register("password", {
                        required: "Enter a new password.",
                        validate: value => {
                          if (!value.trim() || value.length < 12) return "Use at least 12 characters.";
                          return new TextEncoder().encode(value).length <= 72 || "Password exceeds 72 bytes.";
                        },
                      })} />
                      {errors.password && <small role="alert">{errors.password.message}</small>}
                    </label>
                    <label>Confirm password
                      <input type="password" autoComplete="new-password" {...register("confirmation", {
                        required: "Confirm your new password.",
                        validate: value => value === getValues("password") || "Passwords do not match.",
                      })} />
                      {errors.confirmation && <small role="alert">{errors.confirmation.message}</small>}
                    </label>
                  </>
                ) : (
                  <label>Email address
                    <input type="email" autoComplete="email" maxLength={255} {...register("email", {
                      required: "Enter your email address.",
                      setValueAs: value => value.trim(),
                      pattern: { value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: "Enter a valid email address." },
                    })} />
                    {errors.email && <small role="alert">{errors.email.message}</small>}
                  </label>
                )}
              </fieldset>
              {errors.root && <p role="alert">{errors.root.message}</p>}
              <button className="auth-submit" disabled={isSubmitting}>
                {isSubmitting ? <><LoaderCircle className="animate-spin" size={18}/>Please wait…</>
                  : <>{reset ? "Reset password" : "Send reset link"}<ArrowRight size={18}/></>}
              </button>
            </form>
          </>
        )}
        <footer>
          {reset && <><Link to="/forgot-password">Request a new link</Link> · </>}
          <Link to="/login">Back to sign in</Link>
        </footer>
      </section>
    </main>
  );
}
