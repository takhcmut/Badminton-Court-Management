import { Star } from "lucide-react";
import { StarRating } from "./StarRating";
import { getRatingDistributionPercent } from "../utils/ratingDistribution";
import styles from "./ReviewModules.module.css";

export function RatingSummary({ summary }) {
  const average = Number(summary?.average || 0);
  const total = Number(summary?.total || 0);
  const distribution = summary?.distribution || {};

  return (
    <section className={styles.summaryCard}>
      <h3 className={styles.subheading}>Court Ratings</h3>
      <div className={styles.summaryScore}>
        <div className={styles.average}>{average.toFixed(1)}</div>
        <div>
          <StarRating value={Math.round(average)} readOnly />
          <div className={styles.muted}>Based on {total} review{total === 1 ? "" : "s"}</div>
        </div>
      </div>

      <div className={styles.distribution}>
        {[5, 4, 3, 2, 1].map((rating) => {
          const count = Number(distribution?.[rating] || 0);
          const percent = getRatingDistributionPercent(count, total);

          return (
            <div className={styles.distributionRow} key={rating}>
              <span>{rating} <Star size={13} fill="currentColor" color="#fbbf24" /></span>
              <span className={styles.barTrack}>
                <span className={styles.barFill} style={{ width: `${percent}%` }} />
              </span>
              <strong>{count}</strong>
            </div>
          );
        })}
      </div>
    </section>
  );
}
