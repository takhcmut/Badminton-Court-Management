import { Link } from "react-router-dom";
import { useState } from "react";
import styles from "./AuthPage.module.css";
import { requestPasswordReset, resetPassword } from "../api/authApi";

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

function IconMail(props) {
  return (
    <svg viewBox="0 0 24 24" fill="none" {...props}>
      <path
        d="M4 6h16v12H4z"
        stroke="currentColor"
        strokeWidth="2"
        rx="2"
      />
      <path
        d="m5 7 7 6 7-6"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function IconArrowLeft(props) {
  return (
    <svg viewBox="0 0 24 24" fill="none" {...props}>
      <path
        d="M15 18l-6-6 6-6"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function ForgotPasswordPage() {
  const [step, setStep] = useState("request");
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    email: "",
    code: "",
    newPassword: "",
    confirmPassword: "",
  });

  const onChange = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const handleSendResetCode = async (e) => {
    e.preventDefault();

    if (!form.email.trim()) {
      alert("Email cannot be empty");
      return;
    }

    setSubmitting(true);

    try {
      const result = await requestPasswordReset({
        email: form.email.trim(),
      });

      if (!result.success) {
        alert(result.message || "Failed to send reset code");
        return;
      }

      alert(result.message || "Reset code sent successfully");
      setStep("emailSent");
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();

    if (!form.code.trim()) {
      alert("Verification code cannot be empty");
      return;
    }

    if (!form.newPassword.trim()) {
      alert("New password cannot be empty");
      return;
    }

    if (!form.confirmPassword.trim()) {
      alert("Confirm password cannot be empty");
      return;
    }

    if (form.newPassword !== form.confirmPassword) {
      alert("Passwords do not match");
      return;
    }

    setSubmitting(true);

    try {
      const result = await resetPassword({
        email: form.email.trim(),
        code: form.code.trim(),
        newPassword: form.newPassword,
        confirmPassword: form.confirmPassword,
      });

      if (!result.success) {
        alert(result.message || "Failed to reset password");
        return;
      }

      alert(result.message || "Password reset successfully");
      setStep("success");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className={styles.page}>
      <div className={styles.shell}>
        <div className={styles.authBox}>
          <BrandLogo />

          {step === "request" && (
            <>
              <div className={styles.heading}>
                <h1>Reset Password</h1>
                <p>Enter your email to receive reset instructions</p>
              </div>

              <form className={styles.card} onSubmit={handleSendResetCode}>
                <div className={styles.field}>
                  <label htmlFor="forgot-email">Email Address</label>
                  <input
                    id="forgot-email"
                    type="email"
                    placeholder="you@example.com"
                    value={form.email}
                    onChange={(e) => onChange("email", e.target.value)}
                    disabled={submitting}
                  />
                </div>

                <button
                  type="submit"
                  className={styles.primaryBtn}
                  disabled={submitting}
                >
                  <IconMail className={styles.btnIcon} />
                  <span>{submitting ? "Sending..." : "Send Reset Link"}</span>
                </button>

                <Link to="/login" className={styles.backLink}>
                  <IconArrowLeft className={styles.smallIcon} />
                  <span>Back to Login</span>
                </Link>
              </form>
            </>
          )}

          {step === "emailSent" && (
            <>
              <div className={styles.successCard}>
                <div className={styles.successIconWrap}>
                  <IconMail className={styles.successIcon} />
                </div>

                <div className={styles.heading}>
                  <h1>Check your email</h1>
                  <p>
                    We sent a verification code to <strong>{form.email}</strong>.
                    Use that code to reset your password.
                  </p>
                </div>

                <button
                  type="button"
                  className={styles.primaryBtn}
                  onClick={() => setStep("reset")}
                >
                  <IconMail className={styles.btnIcon} />
                  <span>I have a code</span>
                </button>

                <button
                  type="button"
                  className={styles.secondaryBtn}
                  onClick={() => setStep("request")}
                >
                  Use another email
                </button>

                <Link to="/login" className={styles.backLink}>
                  <IconArrowLeft className={styles.smallIcon} />
                  <span>Back to Login</span>
                </Link>
              </div>
            </>
          )}

          {step === "reset" && (
            <>
              <div className={styles.heading}>
                <h1>Reset Password</h1>
                <p>Enter the code from your email and your new password</p>
              </div>

              <form className={styles.card} onSubmit={handleResetPassword}>
                <div className={styles.field}>
                  <label htmlFor="reset-email">Email Address</label>
                  <input
                    id="reset-email"
                    type="email"
                    placeholder="you@example.com"
                    value={form.email}
                    onChange={(e) => onChange("email", e.target.value)}
                    disabled={submitting}
                  />
                </div>

                <div className={styles.field}>
                  <label htmlFor="reset-code">Verification Code</label>
                  <input
                    id="reset-code"
                    type="text"
                    placeholder="Enter 6-digit code"
                    value={form.code}
                    onChange={(e) => onChange("code", e.target.value)}
                    disabled={submitting}
                  />
                </div>

                <div className={styles.field}>
                  <label htmlFor="new-password">New Password</label>
                  <input
                    id="new-password"
                    type="password"
                    placeholder="••••••••"
                    value={form.newPassword}
                    onChange={(e) => onChange("newPassword", e.target.value)}
                    disabled={submitting}
                  />
                </div>

                <div className={styles.field}>
                  <label htmlFor="confirm-password">Confirm New Password</label>
                  <input
                    id="confirm-password"
                    type="password"
                    placeholder="••••••••"
                    value={form.confirmPassword}
                    onChange={(e) => onChange("confirmPassword", e.target.value)}
                    disabled={submitting}
                  />
                </div>

                <button
                  type="submit"
                  className={styles.primaryBtn}
                  disabled={submitting}
                >
                  <IconMail className={styles.btnIcon} />
                  <span>{submitting ? "Updating..." : "Reset Password"}</span>
                </button>

                <button
                  type="button"
                  className={styles.secondaryBtn}
                  onClick={() => setStep("emailSent")}
                  disabled={submitting}
                >
                  Back to Check your email
                </button>

                <Link to="/login" className={styles.backLink}>
                  <IconArrowLeft className={styles.smallIcon} />
                  <span>Back to Login</span>
                </Link>
              </form>
            </>
          )}

          {step === "success" && (
            <>
              <div className={styles.successCard}>
                <div className={styles.successIconWrap}>
                  <IconMail className={styles.successIcon} />
                </div>

                <div className={styles.heading}>
                  <h1>Password reset successful</h1>
                  <p>
                    Your password for <strong>{form.email}</strong> has been updated.
                    Please log in with your new password.
                  </p>
                </div>

                <Link to="/login" className={styles.primaryBtnLink}>
                  <IconArrowLeft className={styles.btnIcon} />
                  <span>Go to Login</span>
                </Link>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
