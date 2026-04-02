import styles from "../pages/StaffCourtBookingsPage.module.css";
import { BookingActionButton } from "./BookingActionButton";
import { BookingStatusBadge } from "./BookingStatusBadge";

function formatPriceVnd(value) {
  const n = Number(value || 0);
  return `${n.toLocaleString("vi-VN")} VND`;
}

function formatDateTime(value) {
  if (!value) return "-";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return "-";

  return d.toLocaleString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

function formatTimeRange(startTime, endTime) {
  if (!startTime || !endTime) return "-";

  const start = new Date(startTime);
  const end = new Date(endTime);

  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) return "-";

  const startText = start.toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });

  const endText = end.toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });

  return `${startText} - ${endText}`;
}

function resolveCustomerName(booking) {
  if (booking?.isGuest) return booking?.guestName || "Guest";
  return booking?.customerName || "-";
}

function resolvePhone(booking) {
  if (booking?.isGuest) return booking?.guestPhone || "-";
  return booking?.phone || booking?.customerPhone || booking?.guestPhone || "-";
}

function renderActions({ booking, loading, onAction, onCheckout, onCheckin }) {
  const status = booking?.status;

  if (status === "COMPLETED") {
    return <div className={styles.completedNote}>Completed</div>;
  }

  if (status === "CONFIRMED") {
    return (
      <div className={styles.cardFooter}>
        <button
          type="button"
          className={`${styles.primaryButton} ${styles.fullWidthButton}`}
          disabled={loading}
          onClick={onCheckin}
        >
          {loading ? "Check-in in progress..." : "Start Check-in"}
        </button>
      </div>
    );
  }

  if (status === "IN_PLAY") {
    return (
      <div className={styles.cardFooter}>
        <button
          type="button"
          className={`${styles.primaryButton} ${styles.fullWidthButton}`}
          disabled={loading}
          onClick={() => onAction?.("CHECK_OUT")}
        >
          {loading ? "Processing..." : "Check Out"}
        </button>
      </div>
    );
  }

  if (status === "CHECKED_OUT") {
    return (
      <div className={styles.cardFooter}>
        <button
          type="button"
          className={`${styles.primaryButton} ${styles.fullWidthButton}`}
          disabled={loading}
          onClick={onCheckout}
        >
          {loading ? "Processing..." : "Checkout Settlement"}
        </button>
      </div>
    );
  }

  if (status === "CHECKED_IN") {
    return (
      <div className={styles.cardFooter}>
        <button
          type="button"
          className={`${styles.primaryButton} ${styles.fullWidthButton}`}
          disabled={loading}
          onClick={() => onAction?.("START_PLAYING")}
        >
          {loading ? "Processing..." : "Start Playing"}
        </button>
      </div>
    );
  }

  return (
    <div className={styles.cardFooter}>
      <BookingActionButton
        status={status}
        loading={loading}
        onClick={onAction}
      />
    </div>
  );
}

export function BookingCard({
  booking,
  loading,
  onAction,
  onCheckout,
  onCheckin,
}) {
  const status = booking?.status;
  const paymentStatus = booking?.paymentStatus || "-";
  const showPrice = !["CANCELLED", "REJECTED"].includes(status);

  return (
    <article className={styles.bookingCard}>
      <div className={styles.bookingHeader}>
        <div className={styles.bookingTitleWrap}>
          <h3 className={styles.bookingTitle}>{booking?.courtName || "-"}</h3>
          <BookingStatusBadge status={status} />
        </div>
      </div>

      <div className={styles.bookingInfoBlock}>
        <div className={styles.bookingIdLabel}>Booking ID</div>
        <div className={styles.bookingIdValue}>
          {booking?.bookingOrderId ||
            booking?.bookingItemId ||
            booking?.id ||
            "-"}
        </div>
      </div>

      <div className={styles.metaGrid}>
        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Customer</div>
          <div className={styles.metaValue}>{resolveCustomerName(booking)}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Phone number</div>
          <div className={styles.metaValue}>{resolvePhone(booking)}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Time slot</div>
          <div className={styles.metaValue}>
            {formatTimeRange(booking?.startTime, booking?.endTime)}
          </div>
        </div>

        {showPrice ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Price</div>
            <div className={styles.metaValue}>
              {formatPriceVnd(booking?.price)}
            </div>
          </div>
        ) : null}

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Payment</div>
          <div className={styles.metaValue}>{paymentStatus}</div>
        </div>

        {booking?.approvedAt ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Approved at</div>
            <div className={styles.metaValue}>
              {formatDateTime(booking?.approvedAt)}
            </div>
          </div>
        ) : null}

        {booking?.cancelledAt ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Cancelled at</div>
            <div className={styles.metaValue}>
              {formatDateTime(booking?.cancelledAt)}
            </div>
          </div>
        ) : null}

        {booking?.cancellationReason ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Cancellation reason</div>
            <div className={styles.metaValue}>
              {booking?.cancellationReason || "-"}
            </div>
          </div>
        ) : null}
      </div>

      {renderActions({
        booking,
        loading,
        onAction,
        onCheckout,
        onCheckin,
      })}
    </article>
  );
}
