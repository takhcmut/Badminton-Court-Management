import { useId } from "react";
import { StarRating } from "./StarRating";
import { buildRatingSummaryRows } from "../utils/ratingSummaryRows";
import styles from "./ReviewModules.module.css";

export function RatingSummary({ summary }) {
  const titleId = useId();
  const totalId = useId();
  const average = Number(summary?.average || 0);
  const total = Number(summary?.total || 0);
  const distribution = summary?.distribution || {};
  const ratingRows = buildRatingSummaryRows(distribution, total);

  return (
    <section
      className={styles.summaryCard}
      aria-labelledby={titleId}
      aria-describedby={totalId}
    >
      <h3 className={styles.subheading} id={titleId}>Court Ratings</h3>

      <div className={styles.ratingSummaryLayout}>
        <div className={styles.ratingOverview}>
          <div className={styles.average}>{average.toFixed(1)}</div>
          <StarRating value={Math.round(average)} readOnly label="Average court rating" />
          <div className={styles.ratingCount} id={totalId}>
            Based on {total} review{total === 1 ? "" : "s"}
          </div>
        </div>

        <div className={styles.distribution} aria-label="Rating distribution">
          {ratingRows.map(({ rating, count, fillStyle }) => {
            return (
              <div
                className={styles.distributionRow}
                key={rating}
                aria-label={`${rating} star${rating === 1 ? "" : "s"}: ${count} review${count === 1 ? "" : "s"}`}
              >
                <span className={styles.ratingNumber} aria-hidden="true">{rating}</span>
                <span className={styles.barTrack} aria-hidden="true">
                  <span className={styles.barFill} style={{ width: fillStyle }} />
                </span>
                <strong className={styles.ratingBarCount}>{count}</strong>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
