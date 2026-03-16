import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import styles from "./AuthPage.module.css";
import { login } from "../api/authApi";
import { getDefaultRouteByRoles, saveAuthSession } from "../utils/authStorage";

function BrandLogo() {
  return (
    <div className={styles.brand}>
      <div className={styles.logo} aria-hidden="true">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none">
          <path
            d="M8 7.5h8M9 3h6a2 2 0 0 1 2 2v14.5a1.5 1.5 0 0 1-1.5 1.5H8.5A1.5 1.5 0 0 1 7 19.5V5a2 2 0 0 1 2-2Z"
            stroke="white"
            strokeWidth="2"
            strokeLinecap="round"
          />
          <path
            d="M12 10v8"
            stroke="white"
            strokeWidth="2"
            strokeLinecap="round"
          />
        </svg>
      </div>

      <span className={styles.brandText}>Court Booking</span>
    </div>
  );
}

function IconLogin(props) {
  return (
    <svg viewBox="0 0 24 24" fill="none" {...props}>
      <path
        d="M14 7l5 5-5 5"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M19 12H9"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
      />
      <path
        d="M5 5v14"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function LoginPage() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    email: "",
    password: "",
    remember: false,
  });

  const [submitting, setSubmitting] = useState(false);

  const onChange = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const onSubmit = async (e) => {
    e.preventDefault();

    if (!form.email.trim()) {
      alert("Email cannot be empty");
      return;
    }

    if (!form.password.trim()) {
      alert("Password cannot be empty");
      return;
    }

    setSubmitting(true);

    try {
      const result = await login({
        email: form.email.trim(),
        password: form.password,
      });

      if (!result.success) {
        alert(result.message || "Login failed");
        return;
      }

      saveAuthSession(result.data, form.remember);

      const redirectPath = getDefaultRouteByRoles(
        result?.data?.user?.roles || []
      );

      alert(result.message || "Login successful");
      navigate(redirectPath, { replace: true });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className={styles.page}>
      <div className={styles.shell}>
        <div className={styles.authBox}>
          <BrandLogo />

          <div className={styles.heading}>
            <h1>Welcome Back</h1>
            <p>Sign in to your account</p>
          </div>

          <form className={styles.card} onSubmit={onSubmit}>
            <div className={styles.field}>
              <label htmlFor="login-email">Email</label>
              <input
                id="login-email"
                type="email"
                placeholder="you@example.com"
                value={form.email}
                onChange={(e) => onChange("email", e.target.value)}
                disabled={submitting}
              />
            </div>

            <div className={styles.field}>
              <label htmlFor="login-password">Password</label>
              <input
                id="login-password"
                type="password"
                placeholder="••••••••"
                value={form.password}
                onChange={(e) => onChange("password", e.target.value)}
                disabled={submitting}
              />
            </div>

            <div className={styles.rowBetween}>
              <label className={styles.checkbox}>
                <input
                  type="checkbox"
                  checked={form.remember}
                  onChange={(e) => onChange("remember", e.target.checked)}
                  disabled={submitting}
                />
                <span>Remember me</span>
              </label>

              <button
                type="button"
                className={styles.textBtn}
                onClick={() => alert("TODO BE: forgot password")}
                disabled={submitting}
              >
                Forgot password?
              </button>
            </div>

            <button type="submit" className={styles.primaryBtn} disabled={submitting}>
              <IconLogin className={styles.btnIcon} />
              <span>{submitting ? "Signing In..." : "Sign In"}</span>
            </button>

            <p className={styles.bottomText}>
              Don&apos;t have an account?{" "}
              <Link to="/register" className={styles.inlineLink}>
                Sign up
              </Link>
            </p>
          </form>
        </div>
      </div>
    </div>
  );
}