import styles from "../pages/TodayBookingsPage.module.css";

const ACTION_META = {
  IN_PROGRESS: {
    label: "Complete Session",
    className: styles.completeBtn,
    nextStatus: "COMPLETED",
  },
  CHECKED_IN: {
    label: "Start Session",
    className: styles.startBtn,
    nextStatus: "IN_PROGRESS",
  },
  PENDING: {
    label: "Check In",
    className: styles.checkInBtn,
    nextStatus: "CHECKED_IN",
  },
};

export function BookingActionButton({ status, loading, onClick }) {
  const meta = ACTION_META[status];

  if (!meta) return null;

  return (
    <button
      type="button"
      className={`${styles.actionButton} ${meta.className}`}
      onClick={() => onClick?.(meta.nextStatus)}
      disabled={loading}
    >
      {loading ? "Processing..." : meta.label}
    </button>
  );
}