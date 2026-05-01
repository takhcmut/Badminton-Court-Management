import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { handleVnpayReturn } from "../../booking/api/bookingApi";
import styles from "./VnpayReturnPage.module.css";

function isPaymentSuccess(responseCode, transactionStatus) {
  if (String(responseCode || "") !== "00") return false;
  return !transactionStatus || String(transactionStatus) === "00";
}

function isAsciiText(value) {
  return /^[\x00-\x7F]*$/.test(String(value || ""));
}

function getDisplayMessage(success, apiMessage) {
  const normalized = String(apiMessage || "").trim();
  const lower = normalized.toLowerCase();

  const defaultSuccessMessage =
    "Your payment has been confirmed successfully. Thank you for your booking.";
  const defaultFailureMessage =
    "The payment was not completed successfully. Please review your booking status.";

  if (success) {
    if (
      !normalized ||
      lower === "transaction successful" ||
      lower === "transaction already processed"
    ) {
      return defaultSuccessMessage;
    }

    return isAsciiText(normalized) ? normalized : defaultSuccessMessage;
  }

  if (
    !normalized ||
    lower === "transaction failed" ||
    lower === "transaction already failed"
  ) {
    return defaultFailureMessage;
  }

  return isAsciiText(normalized) ? normalized : defaultFailureMessage;
}

function isMembershipTxn(txnRef) {
  return String(txnRef || "").startsWith("MEM-");
}

function StatusIcon({ status }) {
  if (status === "loading") {
    return (
      <div
        className={`${styles.statusIcon} ${styles.loadingIcon}`}
        aria-hidden="true"
      >
        <div className={styles.spinner} />
      </div>
    );
  }

  if (status === "success") {
    return (
      <div
        className={`${styles.statusIcon} ${styles.successIcon}`}
        aria-hidden="true"
      >
        <svg viewBox="0 0 48 48" className={styles.iconSvg}>
          <path
            d="M14 24.5L21 31.5L35 17.5"
            fill="none"
            stroke="currentColor"
            strokeWidth="4"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </div>
    );
  }

  return (
    <div
      className={`${styles.statusIcon} ${styles.errorIcon}`}
      aria-hidden="true"
    >
      <svg viewBox="0 0 48 48" className={styles.iconSvg}>
        <path
          d="M17 17L31 31M31 17L17 31"
          fill="none"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
        />
      </svg>
    </div>
  );
}

export function VnpayReturnPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [state, setState] = useState({
    loading: true,
    success: false,
    message: "",
    txnRef: "",
    responseCode: "",
    transactionStatus: "",
  });

  useEffect(() => {
    let isMounted = true;

    async function run() {
      const params = Object.fromEntries(searchParams.entries());

      if (!params?.vnp_TxnRef) {
        if (!isMounted) return;

        setState({
          loading: false,
          success: false,
          message: "Missing return data from VNPAY.",
          txnRef: "",
          responseCode: "",
          transactionStatus: "",
        });
        return;
      }

      try {
        const res = await handleVnpayReturn(params);

        const responseCode =
          res?.data?.responseCode || params?.vnp_ResponseCode || "";
        const transactionStatus =
          res?.data?.transactionStatus || params?.vnp_TransactionStatus || "";
        const success = isPaymentSuccess(responseCode, transactionStatus);

        if (!isMounted) return;

        setState({
          loading: false,
          success,
          message: getDisplayMessage(success, res?.message),
          txnRef: res?.data?.txnRef || params?.vnp_TxnRef || "",
          responseCode,
          transactionStatus,
        });
      } catch {
        const responseCode = params?.vnp_ResponseCode || "";
        const transactionStatus = params?.vnp_TransactionStatus || "";
        const success = isPaymentSuccess(responseCode, transactionStatus);

        if (!isMounted) return;

        setState({
          loading: false,
          success,
          message: success
            ? "Your payment appears successful, but we could not sync the result with our system right now. Please check My Bookings shortly."
            : "We could not verify the payment result at this time. Please check My Bookings again or contact support.",
          txnRef: params?.vnp_TxnRef || "",
          responseCode,
          transactionStatus,
        });
      }
    }

    run();

    return () => {
      isMounted = false;
    };
  }, [searchParams]);

  const status = state.loading ? "loading" : state.success ? "success" : "error";

  const title =
    status === "loading"
      ? "Verifying payment"
      : status === "success"
      ? "Payment successful"
      : "Payment failed";

  const badgeText =
    status === "loading"
      ? "Processing"
      : status === "success"
      ? "Transaction completed"
      : "Transaction failed";

  const liveRole = state.loading ? "status" : state.success ? "status" : "alert";
  const liveMode = state.loading ? "polite" : "assertive";

  const cardClassName = [
    styles.card,
    status === "loading"
      ? styles.cardLoading
      : status === "success"
      ? styles.cardSuccess
      : styles.cardError,
  ].join(" ");
  const membershipPayment = isMembershipTxn(state.txnRef);
  const displayedMessage = membershipPayment && state.success
    ? "Your membership payment has been confirmed successfully."
    : membershipPayment && !state.loading
    ? "The membership payment was not completed successfully. Please review your membership status."
    : state.message;

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <div className={cardClassName} aria-busy={state.loading}>
          <div className={styles.hero} role={liveRole} aria-live={liveMode}>
            <StatusIcon status={status} />

            <span
              className={[
                styles.badge,
                status === "loading"
                  ? styles.badgeLoading
                  : status === "success"
                  ? styles.badgeSuccess
                  : styles.badgeError,
              ].join(" ")}
            >
              {badgeText}
            </span>

            <h1 className={styles.title}>{title}</h1>

            <p className={styles.message}>
              {state.loading
                ? "Please wait while we securely verify your payment with VNPAY. This usually takes only a few seconds."
                : displayedMessage}
            </p>

            {state.loading && (
              <p className={styles.loadingSubtext}>
                Please do not close or refresh this page.
              </p>
            )}
          </div>

          {!state.loading && (
            <>
              <div className={styles.summary}>
                <div className={styles.summaryItem}>
                  <span className={styles.summaryLabel}>Transaction reference</span>
                  <strong className={styles.summaryValue}>
                    {state.txnRef || "-"}
                  </strong>
                </div>

                <div className={styles.summaryItem}>
                  <span className={styles.summaryLabel}>Response code</span>
                  <strong className={styles.summaryValue}>
                    {state.responseCode || "-"}
                  </strong>
                </div>

                <div className={styles.summaryItem}>
                  <span className={styles.summaryLabel}>Transaction status</span>
                  <strong className={styles.summaryValue}>
                    {state.transactionStatus || "-"}
                  </strong>
                </div>
              </div>

              <div className={styles.noteBox}>
                <h2 className={styles.noteTitle}>Additional information</h2>
                <p className={styles.noteText}>
                  {state.success
                    ? membershipPayment
                      ? "You can visit Membership Packages to review your active package and discount."
                      : "You can visit My Bookings to review your booking status and payment details."
                    : membershipPayment
                    ? "If money was deducted but your membership status has not updated yet, please check Membership Packages again or contact support."
                    : "If money was deducted but your booking status has not updated yet, please check My Bookings again or contact support."}
                </p>
              </div>

              <div className={styles.actions}>
                <button
                  type="button"
                  className={styles.primaryButton}
                  onClick={() => navigate(membershipPayment ? "/membership-packages" : "/my-bookings", { replace: true })}
                >
                  {membershipPayment ? "View memberships" : "View my bookings"}
                </button>

                <button
                  type="button"
                  className={styles.secondaryButton}
                  onClick={() => navigate("/courts", { replace: true })}
                >
                  Back to Courts
                </button>
              </div>
            </>
          )}
        </div>
      </Container>

      <CourtFooter />
    </div>
  );
}
