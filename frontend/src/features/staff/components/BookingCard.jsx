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

  return d.toLocaleString("en-GB", {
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

  const startText = start.toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });

  const endText = end.toLocaleTimeString("en-GB", {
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

export function BookingCard({ booking, loading, onAction }) {
  const isCompleted = booking?.status === "COMPLETED";
  const showPrice = !["COMPLETED", "CANCELLED", "REJECTED"].includes(booking?.status);

  return (
    <article className={styles.bookingCard}>
      <div className={styles.bookingHeader}>
        <div className={styles.bookingTitleWrap}>
          <h3 className={styles.bookingTitle}>{booking?.courtName || "-"}</h3>
          <BookingStatusBadge status={booking?.status} />
        </div>
      </div>

      <div className={styles.bookingInfoBlock}>
        <div className={styles.bookingIdLabel}>Booking ID:</div>
        <div className={styles.bookingIdValue}>
          {booking?.bookingOrderId || "-"}
        </div>
      </div>

      <div className={styles.metaGrid}>
        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Customer</div>
          <div className={styles.metaValue}>{resolveCustomerName(booking)}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Phone</div>
          <div className={styles.metaValue}>{resolvePhone(booking)}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Time Slot</div>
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

        {booking?.checkInTime ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Check-in Time</div>
            <div className={styles.metaValue}>
              {formatDateTime(booking?.checkInTime)}
            </div>
          </div>
        ) : null}

        {booking?.approvedAt ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Approved At</div>
            <div className={styles.metaValue}>
              {formatDateTime(booking?.approvedAt)}
            </div>
          </div>
        ) : null}

        {booking?.cancelledAt ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Cancelled At</div>
            <div className={styles.metaValue}>
              {formatDateTime(booking?.cancelledAt)}
            </div>
          </div>
        ) : null}

        {booking?.cancellationReason ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Cancellation Reason</div>
            <div className={styles.metaValue}>
              {booking?.cancellationReason || "-"}
            </div>
          </div>
        ) : null}
      </div>

      {isCompleted ? (
        <div className={styles.completedNote}>Session completed</div>
      ) : (
        <BookingActionButton
          status={booking?.status}
          loading={loading}
          onClick={onAction}
        />
      )}
    </article>
  );
}