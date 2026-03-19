import styles from "../pages/TodayBookingsPage.module.css";

export function TodayBookingsStats({ stats }) {
  return (
    <section className={styles.statsGrid}>
      <div className={styles.statCard}>
        <div className={styles.statLabel}>Total</div>
        <div className={styles.statValue}>{stats?.total || 0}</div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Pending</div>
        <div className={`${styles.statValue} ${styles.pendingText}`}>
          {stats?.pending || 0}
        </div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Active</div>
        <div className={`${styles.statValue} ${styles.activeText}`}>
          {stats?.active || 0}
        </div>
      </div>

      <div className={styles.statCard}>
        <div className={styles.statLabel}>Completed</div>
        <div className={styles.statValue}>{stats?.completed || 0}</div>
      </div>
    </section>
  );
}