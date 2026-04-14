import { useMemo, useState } from "react";
import {
  CalendarDays,
  CheckCircle2,
  Clock3,
  Download,
  MapPin,
  Share2,
  Wallet,
} from "lucide-react";
import { useLocation, useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import styles from "./BookingConfirmedPage.module.css";

const BOOKING_CONFIRMATION_STORAGE_KEY = "latest-booking-confirmation";

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

function formatDate(value) {
  if (!value) return "-";

  return new Date(value).toLocaleDateString("en-US", {
    weekday: "long",
    month: "long",
    day: "numeric",
    year: "numeric",
  });
}

function formatTime(value) {
  if (!value) return "-";

  return new Date(value).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  return `${formatTime(start)} - ${formatTime(end)}`;
}

function buildReference(orderId, txnRef) {
  if (orderId) {
    return String(orderId).replaceAll("-", "").slice(0, 10).toUpperCase();
  }

  if (txnRef) {
    return String(txnRef).replaceAll("-", "").slice(0, 10).toUpperCase();
  }

  return `BK${Date.now().toString().slice(-8)}`;
}

function getStoredConfirmation() {
  try {
    const raw = sessionStorage.getItem(BOOKING_CONFIRMATION_STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function getSummaryMeta(items = []) {
  if (!items.length) {
    return {
      dateLabel: "-",
      timeLabel: "-",
    };
  }

  const sorted = [...items].sort(
    (a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime()
  );

  const first = sorted[0];
  const last = sorted[sorted.length - 1];

  const sameDay = sorted.every((item) => {
    return (
      new Date(item.startTime).toDateString() ===
      new Date(first.startTime).toDateString()
    );
  });

  return {
    dateLabel: sameDay ? formatDate(first.startTime) : "Multiple dates selected",
    timeLabel: sameDay
      ? formatTimeRange(first.startTime, last.endTime)
      : `${sorted.length} slot groups selected`,
  };
}

export default function BookingConfirmedPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [feedback, setFeedback] = useState("");

  const confirmation =
    location.state?.bookingConfirmed || getStoredConfirmation();

  const summary = useMemo(() => {
    return getSummaryMeta(
      confirmation?.items || confirmation?.order?.items || []
    );
  }, [confirmation]);

  const bookingReference = buildReference(
    confirmation?.order?.id,
    confirmation?.paymentTxnRef
  );

  const isPaid = confirmation?.paymentStatus === "PAID";
  const isUnpaid = confirmation?.paymentStatus === "UNPAID";
  const isPending = confirmation?.paymentStatus === "PENDING";

  const pageTitle = isPaid
    ? "Payment Confirmed"
    : isUnpaid
    ? "Booking Created"
    : "Payment Pending";
  const pageSubtitle = isPaid
    ? "Your booking has been confirmed successfully."
    : isUnpaid
    ? "Your booking was created, but the VNPay payment link is not available right now. You can review it from My Bookings."
    : "Your booking was created. Please complete payment via VNPay to finish confirmation.";

  const handleDownloadReceipt = () => {
    window.print();
  };

  const handleShareBooking = async () => {
    const shareText = [
      `Booking Reference: ${bookingReference}`,
      `Venue: ${confirmation?.court?.name || "Court Booking"}`,
      `Date: ${summary.dateLabel}`,
      `Time: ${summary.timeLabel}`,
      `Total: ${formatPrice(confirmation?.totalPrice)}`,
      `Payment Status: ${confirmation?.paymentStatus || "PENDING"}`,
    ].join("\n");

    try {
      if (navigator.share) {
        await navigator.share({
          title: pageTitle,
          text: shareText,
        });
        setFeedback("Booking details shared successfully.");
        return;
      }

      await navigator.clipboard.writeText(shareText);
      setFeedback("Booking details copied to clipboard.");
    } catch {
      setFeedback("Unable to share booking details right now.");
    }
  };

  const handleContinuePayment = () => {
    if (!confirmation?.paymentUrl) {
      setFeedback("Payment URL is not available.");
      return;
    }

    window.location.replace(confirmation.paymentUrl);
  };

  if (!confirmation) {
    return (
      <div className={styles.page}>
        <CourtHeader />
        <Container className={styles.container}>
          <div className={styles.stateCard}>
            <h1 className={styles.stateTitle}>Confirmation not found</h1>
            <p className={styles.stateText}>
              We could not find your latest booking details. You can still review
              your sessions in My Bookings.
            </p>
            <button
              type="button"
              className={styles.primaryButton}
              onClick={() => navigate("/my-bookings", { replace: true })}
            >
              View My Bookings
            </button>
          </div>
        </Container>
        <CourtFooter />
      </div>
    );
  }

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <div className={styles.contentShell}>
          <div className={styles.successState}>
            <div className={styles.successIcon}>
              {isPaid ? (
                <CheckCircle2 className={styles.successIconSvg} />
              ) : (
                <Wallet className={styles.successIconSvg} />
              )}
            </div>
            <h1 className={styles.title}>{pageTitle}</h1>
            <p className={styles.subtitle}>{pageSubtitle}</p>
          </div>

          <section className={styles.referenceCard}>
            <div className={styles.referenceHeader}>
              <div className={styles.referenceLabel}>Booking Reference</div>
              <div className={styles.referenceValue}>{bookingReference}</div>
            </div>

            <div className={styles.referenceBody}>
              <div className={styles.venueBlock}>
                <h2 className={styles.venueName}>
                  {confirmation?.court?.name || "Court Booking"}
                </h2>
                <div className={styles.venueAddress}>
                  <MapPin className={styles.metaIcon} />
                  <span>
                    {confirmation?.court?.address || "Address not available"}
                  </span>
                </div>
              </div>

              <div className={styles.metaGrid}>
                <div className={styles.metaItem}>
                  <CalendarDays className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Date</div>
                    <div className={styles.metaValue}>{summary.dateLabel}</div>
                  </div>
                </div>

                <div className={styles.metaItem}>
                  <Clock3 className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Time</div>
                    <div className={styles.metaValue}>{summary.timeLabel}</div>
                  </div>
                </div>
              </div>

              <div className={styles.sectionDivider} />

              <div className={styles.infoSection}>
                <h3 className={styles.sectionTitle}>Customer Information</h3>

                <div className={styles.infoGrid}>
                  <span>Name:</span>
                  <strong>{confirmation?.customer?.fullName || "-"}</strong>

                  <span>Phone:</span>
                  <strong>{confirmation?.customer?.phone || "-"}</strong>

                  <span>Email:</span>
                  <strong>{confirmation?.customer?.email || "-"}</strong>
                </div>
              </div>

              <div className={styles.totalRow}>
                <span>{isPaid ? "Total Paid" : "Amount Due"}</span>
                <strong>{formatPrice(confirmation?.totalPrice)}</strong>
              </div>
            </div>
          </section>

          <div className={styles.inlineActions}>
            <button
              type="button"
              className={styles.actionButton}
              onClick={handleDownloadReceipt}
            >
              <Download className={styles.buttonIcon} />
              <span>Download Receipt</span>
            </button>

            <button
              type="button"
              className={styles.actionButton}
              onClick={handleShareBooking}
            >
              <Share2 className={styles.buttonIcon} />
              <span>Share Booking</span>
            </button>
          </div>

          {feedback ? <div className={styles.feedbackBox}>{feedback}</div> : null}

          <section className={styles.infoBox}>
            <h3 className={styles.infoBoxTitle}>Important Information</h3>
            <ul className={styles.infoList}>
              <li>Please arrive at least 10 minutes before your scheduled time.</li>
              <li>Bring your booking reference number: {bookingReference}</li>
              <li>Cancellations should be made at least 2 hours in advance.</li>
              <li>Payment method: VNPay</li>
              <li>
                Payment status: {confirmation?.paymentStatus || "PENDING"}
              </li>
            </ul>
          </section>

          <div className={styles.bottomActions}>
            {isPending ? (
              <button
                type="button"
                className={styles.primaryButton}
                onClick={handleContinuePayment}
              >
                Continue to VNPay
              </button>
            ) : (
              <button
                type="button"
                className={styles.primaryButton}
                onClick={() => navigate("/my-bookings", { replace: true })}
              >
                View My Bookings
              </button>
            )}

              <button
                type="button"
                className={styles.secondaryButton}
                onClick={() =>
                  navigate(
                    confirmation?.court?.id
                      ? `/courts/${confirmation.court.id}`
                      : "/courts",
                    { replace: true }
                  )
                }
              >
              Book Another Court
            </button>
          </div>
        </div>
      </Container>

      <CourtFooter />
    </div>
  );
}
