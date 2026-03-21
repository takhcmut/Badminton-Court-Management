import styles from "../pages/StaffCourtBookingsPage.module.css";

export function BookingsStats({ stats }) {
  const safeStats = {
    total: Number(stats?.total || 0),
    pending: Number(stats?.pending || 0),
    active: Number(stats?.active || 0),
    completed: Number(stats?.completed || 0),
  };

  return (
    <section className={styles.statsGrid}>
      <div className={styles.statCard}>
        <span className={styles.statLabel}>Total</span>
        <strong className={styles.statValue}>{safeStats.total}</strong>
      </div>

      <div className={styles.statCard}>
        <span className={styles.statLabel}>Pending</span>
        <strong className={`${styles.statValue} ${styles.pendingText}`}>
          {safeStats.pending}
        </strong>
      </div>

      <div className={styles.statCard}>
        <span className={styles.statLabel}>Active</span>
        <strong className={`${styles.statValue} ${styles.activeText}`}>
          {safeStats.active}
        </strong>
      </div>

      <div className={styles.statCard}>
        <span className={styles.statLabel}>Completed</span>
        <strong className={styles.statValue}>{safeStats.completed}</strong>
      </div>
    </section>
  );
}