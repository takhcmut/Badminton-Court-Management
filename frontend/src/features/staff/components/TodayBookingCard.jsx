import { BookingStatusBadge } from "./BookingStatusBadge";
import { BookingActionButton } from "./BookingActionButton";
import styles from "../pages/TodayBookingsPage.module.css";

function formatPriceVnd(value) {
  const n = Number(value || 0);
  return `${n.toLocaleString("vi-VN")} VND`;
}

export function TodayBookingCard({ booking, loading, onAction }) {
  return (
    <article className={styles.bookingCard}>
      <div className={styles.bookingHeader}>
        <div className={styles.bookingTitleWrap}>
          <h3 className={styles.bookingTitle}>{booking?.courtName}</h3>
          <BookingStatusBadge status={booking?.status} />
        </div>
      </div>

      <div className={styles.bookingInfoBlock}>
        <div className={styles.bookingIdLabel}>Booking ID:</div>
        <div className={styles.bookingIdValue}>{booking?.bookingId || "-"}</div>
      </div>

      <div className={styles.metaGrid}>
        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Customer</div>
          <div className={styles.metaValue}>{booking?.customerName || "-"}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Phone</div>
          <div className={styles.metaValue}>{booking?.phone || "-"}</div>
        </div>

        <div className={styles.metaItem}>
          <div className={styles.metaLabel}>Time Slot</div>
          <div className={styles.metaValue}>{booking?.timeSlot || "-"}</div>
        </div>

        {booking?.status === "PENDING" ? (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Price</div>
            <div className={styles.metaValue}>{formatPriceVnd(booking?.price)}</div>
          </div>
        ) : (
          <div className={styles.metaItem}>
            <div className={styles.metaLabel}>Check-in Time</div>
            <div className={styles.metaValue}>{booking?.checkInTime || "-"}</div>
          </div>
        )}
      </div>

      {booking?.status === "COMPLETED" ? (
        <div className={styles.completedNote}>
          {booking?.note || "Session completed"}
        </div>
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