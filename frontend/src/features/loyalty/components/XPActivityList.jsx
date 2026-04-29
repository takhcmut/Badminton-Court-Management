import { History, WalletCards } from "lucide-react";
import styles from "./LoyaltyModules.module.css";

function formatDate(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-US", { month: "short", day: "numeric" });
}

export function XPActivityList({ activities = [] }) {
  return (
    <section className={styles.panel}>
      <h3 className={styles.panelTitle}>
        <History size={20} />
        Recent XP Activity
      </h3>

      <div className={styles.activityList}>
        {activities.slice(0, 6).map((activity) => (
          <div key={activity.id} className={styles.activityRow}>
            <span className={styles.activityIcon}>
              <WalletCards size={18} />
            </span>
            <div>
              <div className={styles.activityTitle}>{activity.description}</div>
              <div className={styles.activityDate}>{formatDate(activity.createdAt)}</div>
            </div>
            <span className={styles.xpPill}>+{activity.xp} XP</span>
          </div>
        ))}
      </div>
    </section>
  );
}
