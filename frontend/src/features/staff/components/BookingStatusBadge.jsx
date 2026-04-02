import styles from "../pages/StaffCourtBookingsPage.module.css";

const STATUS_META = {
  COMPLETED: { label: "Completed", className: styles.completedBadge },
  IN_PLAY: { label: "In Progress", className: styles.progressBadge },
  IN_PROGRESS: { label: "In Progress", className: styles.progressBadge },
  CONFIRMED: { label: "Confirmed", className: styles.checkedInBadge },
  CHECKED_IN: { label: "Checked In", className: styles.checkedInBadge },
  CHECKED_OUT: { label: "Checked Out", className: styles.completedBadge },
  PENDING: { label: "Pending", className: styles.pendingBadge },
  REJECTED: { label: "Rejected", className: styles.rejectedBadge },
  CANCELLED: { label: "Cancelled", className: styles.cancelledBadge },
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
