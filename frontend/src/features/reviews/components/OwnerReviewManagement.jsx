import { useCallback, useEffect, useMemo, useState } from "react";
import { MessageSquareText, Search, Star } from "lucide-react";
import {
  listOwnerReviews,
  saveOwnerReply,
  toggleReviewPinned,
  updateReviewVisibility,
} from "../api/reviewApi";
import { RatingSummary } from "./RatingSummary";
import { ReviewCard } from "./ReviewCard";
import styles from "./ReviewModules.module.css";

const STATUS_OPTIONS = [
  { value: "all", label: "All Statuses" },
  { value: "published", label: "Published" },
  { value: "hidden", label: "Hidden" },
  { value: "pinned", label: "Pinned" },
  { value: "replied", label: "Replied" },
  { value: "unreplied", label: "Unreplied" },
];

const DATE_OPTIONS = [
  { value: "all", label: "All time" },
  { value: "7", label: "Last 7 days" },
  { value: "30", label: "Last 30 days" },
  { value: "90", label: "Last 90 days" },
];

function isInsideDateRange(review, dateRange) {
  const days = Number(dateRange || 0);
  if (!days) return true;

  const createdAt = new Date(review?.createdAt).getTime();
  if (!Number.isFinite(createdAt)) return true;

  const min = Date.now() - days * 24 * 60 * 60 * 1000;
  return createdAt >= min;
}

export function OwnerReviewManagement() {
  const [query, setQuery] = useState("");
  const [rating, setRating] = useState("");
  const [status, setStatus] = useState("all");
  const [dateRange, setDateRange] = useState("30");
  const [courtId, setCourtId] = useState("");
  const [reviews, setReviews] = useState([]);
  const [summary, setSummary] = useState({ average: 0, total: 0, distribution: {} });
  const [courts, setCourts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const filters = useMemo(
    () => ({
      query,
      rating,
      status,
      courtId,
    }),
    [courtId, query, rating, status]
  );

  const loadReviews = useCallback(async () => {
    setLoading(true);
    setError("");

    const result = await listOwnerReviews(filters);
    setLoading(false);

    if (!result?.success) {
      setError(result?.message || "Unable to load reviews.");
      setReviews([]);
      return;
    }

    setReviews((result.data.items || []).filter((review) => isInsideDateRange(review, dateRange)));
    setSummary(result.data.summary || { average: 0, total: 0, distribution: {} });
    setCourts(result.data.courts || []);
  }, [dateRange, filters]);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      loadReviews();
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [loadReviews]);

  const empty = !loading && reviews.length === 0;

  return (
    <section className={`${styles.managementShell} ${styles.module}`}>
      <div className={styles.sectionHeader}>
        <div>
          <h2 className={styles.sectionTitle}>Review Management</h2>
          <p className={styles.sectionText}>Monitor player feedback, replies, pinned reviews, and moderation status.</p>
        </div>
      </div>

      <div className={styles.managementGrid}>
        <aside>
          <RatingSummary summary={summary} />

          <div className={styles.ownerPanel} style={{ marginTop: 16 }}>
            <div className={styles.inlineGroup}>
              <Search size={18} />
              <h3 className={styles.subheading} style={{ margin: 0 }}>Filters</h3>
            </div>

            <div className={styles.ownerFilters}>
              <label>
                <span className={styles.muted}>Search reviews</span>
                <input
                  className={styles.input}
                  value={query}
                  onChange={(event) => setQuery(event.target.value)}
                  placeholder="Search by player, court, or text"
                />
              </label>

              <label>
                <span className={styles.muted}>Rating</span>
                <select className={styles.filterSelect} value={rating} onChange={(event) => setRating(event.target.value)}>
                  <option value="">All Ratings</option>
                  {[5, 4, 3, 2, 1].map((value) => (
                    <option key={value} value={value}>{value} Stars</option>
                  ))}
                </select>
              </label>

              <label>
                <span className={styles.muted}>Status</span>
                <select className={styles.filterSelect} value={status} onChange={(event) => setStatus(event.target.value)}>
                  {STATUS_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </label>

              <label>
                <span className={styles.muted}>Date range</span>
                <select className={styles.filterSelect} value={dateRange} onChange={(event) => setDateRange(event.target.value)}>
                  {DATE_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </label>

              <label>
                <span className={styles.muted}>Court</span>
                <select className={styles.filterSelect} value={courtId} onChange={(event) => setCourtId(event.target.value)}>
                  <option value="">All courts</option>
                  {courts.map((court) => (
                    <option key={court.id} value={court.id}>{court.name}</option>
                  ))}
                </select>
              </label>
            </div>
          </div>
        </aside>

        <div>
          <div className={styles.ownerPanel} style={{ marginBottom: 16 }}>
            <div className={styles.summaryTop}>
              <div className={styles.inlineGroup}>
                <MessageSquareText size={20} />
                <strong>{reviews.length} review{reviews.length === 1 ? "" : "s"} in view</strong>
              </div>
              <div className={styles.inlineGroup}>
                <Star size={17} fill="currentColor" color="#fbbf24" />
                <span className={styles.muted}>Owner actions sync to public reviews.</span>
              </div>
            </div>
          </div>

          {error ? <div className={`${styles.alert} ${styles.alertError}`}>{error}</div> : null}
          {loading ? <div className={styles.emptyState}>Loading reviews...</div> : null}
          {empty ? <div className={styles.emptyState}>No reviews match these filters.</div> : null}

          <div className={styles.managementList}>
            {reviews.map((review) => (
              <ReviewCard
                key={review.id}
                review={review}
                mode="owner"
                onChanged={loadReviews}
                onPin={toggleReviewPinned}
                onVisibility={updateReviewVisibility}
                onOwnerReply={saveOwnerReply}
              />
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
