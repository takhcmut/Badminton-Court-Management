import styles from "../pages/StaffCourtBookingsPage.module.css";

const ACTION_META = {
  CHECKED_IN: {
    label: "Start Playing",
    className: styles.startBtn,
    action: "START_PLAYING",
  },
  IN_PROGRESS: {
    label: "Check Out",
    className: styles.completeBtn,
    action: "CHECK_OUT",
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
