import styles from "../pages/TodayBookingsPage.module.css";

const STATUS_META = {
  COMPLETED: { label: "Completed", className: styles.completedBadge },
  IN_PROGRESS: { label: "In Progress", className: styles.progressBadge },
  CHECKED_IN: { label: "Checked In", className: styles.checkedInBadge },
  PENDING: { label: "Pending", className: styles.pendingBadge },
};

export function BookingStatusBadge({ status }) {
  const meta = STATUS_META[status] || {
    label: status || "Unknown",
    className: styles.pendingBadge,
  };

  return (
    <span className={`${styles.statusBadge} ${meta.className}`}>
      {meta.label}
    </span>
  );
}