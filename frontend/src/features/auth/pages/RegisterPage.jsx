import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import styles from "./AuthPage.module.css";
import { register } from "../api/authApi";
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

function IconUserPlus(props) {
  return (
    <svg viewBox="0 0 24 24" fill="none" {...props}>
      <path
        d="M15 19c0-2.209-2.239-4-5-4s-5 1.791-5 4"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
      />
      <circle
        cx="10"
        cy="8"
        r="3"
        stroke="currentColor"
        strokeWidth="2"
      />
      <path
        d="M19 8v6"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
      />
      <path
        d="M16 11h6"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function RegisterPage() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: "",
    email: "",
    accountType: "",
    password: "",
    confirmPassword: "",
  });

  const [submitting, setSubmitting] = useState(false);

  const onChange = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const onSubmit = async (e) => {
    e.preventDefault();

    if (!form.fullName.trim()) {
      alert("Full name cannot be empty");
      return;
    }

    if (!form.email.trim()) {
      alert("Email cannot be empty");
      return;
    }

    if (!form.accountType) {
      alert("Please select an account type");
      return;
    }

    if (!form.password) {
      alert("Password cannot be empty");
      return;
    }

    if (form.password.length < 6) {
      alert("Password must be at least 6 characters");
      return;
    }

    if (form.password !== form.confirmPassword) {
      alert("Confirm password does not match");
      return;
    }

    setSubmitting(true);

    try {
      const result = await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        accountType: form.accountType,
        password: form.password,
      });

      if (!result.success) {
        alert(result.message || "Registration failed");
        return;
      }

      saveAuthSession(result.data, true);

      const redirectPath = getDefaultRouteByRoles(
        result?.data?.user?.roles || []
      );

      alert(result.message || "Registration successful");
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
            <h1>Create Account</h1>
            <p>Sign up to get started</p>
          </div>

          <form className={styles.card} onSubmit={onSubmit}>
            <div className={styles.field}>
              <label htmlFor="register-name">Full Name</label>
              <input
                id="register-name"
                type="text"
                placeholder="John Doe"
                value={form.fullName}
                onChange={(e) => onChange("fullName", e.target.value)}
                disabled={submitting}
              />
            </div>

            <div className={styles.field}>
              <label htmlFor="register-email">Email</label>
              <input
                id="register-email"
                type="email"
                placeholder="you@example.com"
                value={form.email}
                onChange={(e) => onChange("email", e.target.value)}
                disabled={submitting}
              />
            </div>

            <div className={styles.field}>
              <label htmlFor="register-account-type">Account Type</label>
              <select
                id="register-account-type"
                value={form.accountType}
                onChange={(e) => onChange("accountType", e.target.value)}
                disabled={submitting}
              >
                <option value="">Select account type</option>
                <option value="PLAYER">Player</option>
                <option value="OWNER">Owner</option>
                <option value="STAFF">Staff</option>
              </select>
            </div>

            <div className={styles.field}>
              <label htmlFor="register-password">Password</label>
              <input
                id="register-password"
                type="password"
                placeholder="••••••••"
                value={form.password}
                onChange={(e) => onChange("password", e.target.value)}
                disabled={submitting}
              />
            </div>

            <div className={styles.field}>
              <label htmlFor="register-confirm-password">Confirm Password</label>
              <input
                id="register-confirm-password"
                type="password"
                placeholder="••••••••"
                value={form.confirmPassword}
                onChange={(e) => onChange("confirmPassword", e.target.value)}
                disabled={submitting}
              />
            </div>

            <button type="submit" className={styles.primaryBtn} disabled={submitting}>
              <IconUserPlus className={styles.btnIcon} />
              <span>{submitting ? "Creating..." : "Create Account"}</span>
            </button>

            <p className={styles.bottomText}>
              Already have an account?{" "}
              <Link to="/login" className={styles.inlineLink}>
                Sign in
              </Link>
            </p>
          </form>
        </div>
      </div>
    </div>
  );
}