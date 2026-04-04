import styles from "../pages/StaffCourtBookingsPage.module.css";
export default function BookingsStats({ stats }) {
  const safeStats = {
    total: stats?.total ?? 0,
    pending: stats?.pending ?? 0,
    active: stats?.active ?? 0,
    completed: stats?.completed ?? 0,
  };

  return (
    <section className={styles.statsGrid}>
      <div className={styles.statCard}>
        <div className={styles.statLabel}>Total</div>
        <div className={styles.statValue}>{safeStats.total}</div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Pending</div>
        <div className={`${styles.statValue} ${styles.pendingText}`}>
          {safeStats.pending}
        </div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Active</div>
        <div className={`${styles.statValue} ${styles.activeText}`}>
          {safeStats.active}
        </div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Completed</div>
        <div className={styles.statValue}>{safeStats.completed}</div>
      </div>
    </section>
  );
}