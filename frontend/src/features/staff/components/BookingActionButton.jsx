import styles from "../pages/StaffCourtBookingsPage.module.css";

const ACTION_META = {
  PENDING: {
    label: "Check In",
    className: styles.checkInBtn,
    action: "APPROVE",
  },
  CONFIRMED: {
    label: "Start Session",
    className: styles.startBtn,
    action: "START",
  },
  CHECKED_IN: {
    label: "Start Session",
    className: styles.startBtn,
    action: "START",
  },
  IN_PLAY: {
    label: "Complete Session",
    className: styles.completeBtn,
    action: "COMPLETE",
  },
  IN_PROGRESS: {
    label: "Complete Session",
    className: styles.completeBtn,
    action: "COMPLETE",
  },
};

export function BookingActionButton({ status, loading, onClick }) {
  const meta = ACTION_META[status];

  if (!meta) return null;

  return (
    <button
      type="button"
      className={`${styles.actionButton} ${meta.className}`}
      onClick={() => onClick?.(meta.action)}
      disabled={loading}
    >
      {loading ? "Processing..." : meta.label}
    </button>
  );
}