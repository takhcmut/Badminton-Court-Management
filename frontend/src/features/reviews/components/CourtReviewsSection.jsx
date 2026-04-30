import { useCallback, useEffect, useMemo, useState } from "react";
import { Edit3, LogIn, RefreshCcw } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import {
  getCompletedBookingForCourt,
  listCourtReviews,
  subscribeToCourtReviews,
} from "../api/reviewApi";
import { canLoadMoreReviews } from "../utils/reviewPagination";
import { BookingReviewForm } from "./BookingReviewForm";
import { RatingSummary } from "./RatingSummary";
import { ReviewCard } from "./ReviewCard";
import styles from "./ReviewModules.module.css";

const SORT_OPTIONS = [
  { value: "relevant", label: "Most Relevant" },
  { value: "newest", label: "Newest" },
  { value: "highest", label: "Highest Rating" },
  { value: "lowest", label: "Lowest Rating" },
];

function getBookingId(booking, courtId, userId) {
  return (
    booking?.bookingItemId ||
    booking?.bookingOrderId ||
    booking?.id ||
    `court-${courtId}-${userId}`
  );
}

export function CourtReviewsSection({ courtId, court }) {
  const navigate = useNavigate();
  const { loggedIn } = useAuthSession();
  const [reviews, setReviews] = useState([]);
  const [summary, setSummary] = useState({ average: 0, total: 0, distribution: {} });
  const [filteredTotal, setFilteredTotal] = useState(0);
  const [ratingFilter, setRatingFilter] = useState("");
  const [sort, setSort] = useState("relevant");
  const [limit, setLimit] = useState(3);
  const [eligibleBooking, setEligibleBooking] = useState(null);
  const [eligibilityLoaded, setEligibilityLoaded] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [refreshing, setRefreshing] = useState(false);

  const userId = getCurrentUserId();
  const courtName = court?.name || "SmashPoint Court";

  const filters = useMemo(
    () => ({
      rating: ratingFilter,
      sort,
      limit,
      page: 1,
      courtName,
    }),
    [courtName, limit, ratingFilter, sort]
  );

  const loadReviews = useCallback(async () => {
    setRefreshing(true);
    const result = await listCourtReviews(courtId, filters);
    setRefreshing(false);

    if (result?.success) {
      setReviews(result.data.items || []);
      setSummary(result.data.summary || { average: 0, total: 0, distribution: {} });
      setFilteredTotal(Number(result.data.total || 0));
    }
  }, [courtId, filters]);

  useEffect(() => {
    if (!courtId) return undefined;

    return subscribeToCourtReviews(courtId, (result) => {
      if (result?.success) {
        setReviews(result.data.items || []);
        setSummary(result.data.summary || { average: 0, total: 0, distribution: {} });
        setFilteredTotal(Number(result.data.total || 0));
      }
    }, filters);
  }, [courtId, filters]);

  useEffect(() => {
    let cancelled = false;

    async function loadEligibility() {
      setEligibilityLoaded(false);

      if (!loggedIn || !userId || !courtId) {
        setEligibleBooking(null);
        setEligibilityLoaded(true);
        return;
      }

      const booking = await getCompletedBookingForCourt(courtId, userId);
      if (!cancelled) {
        setEligibleBooking(booking);
        setEligibilityLoaded(true);
      }
    }

    loadEligibility();
    return () => {
      cancelled = true;
    };
  }, [courtId, loggedIn, userId]);

  const totalAvailable = Number(filteredTotal || 0);
  const canLoadMore = canLoadMoreReviews(reviews, totalAvailable);
  const canReview = loggedIn && Boolean(eligibleBooking);

  return (
    <section className={`${styles.reviewsShell} ${styles.module}`}>
      <div className={styles.sectionHeader}>
        <div>
          <h2 className={styles.sectionTitle}>Reviews</h2>
          <p className={styles.sectionText}>Player feedback updates automatically for this court.</p>
        </div>
        <button type="button" className={styles.secondaryButton} onClick={loadReviews} disabled={refreshing}>
          <RefreshCcw size={16} />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <div className={styles.reviewLayout}>
        <aside className={styles.leftRail}>
          <RatingSummary summary={summary} />

          <div className={styles.notice}>
            <h3 className={styles.noticeTitle}>Played here recently?</h3>
            {canReview ? (
              <>
                <p className={styles.sectionText}>Share your experience to help other players.</p>
                <button type="button" className={styles.primaryButton} onClick={() => setShowForm((value) => !value)}>
                  <Edit3 size={16} />
                  Write a review
                </button>
              </>
            ) : !loggedIn ? (
              <>
                <p className={styles.sectionText}>Log in to review or reply to published reviews.</p>
                <button type="button" className={styles.secondaryButton} onClick={() => navigate("/login")}>
                  <LogIn size={16} />
                  Log in to review or reply
                </button>
              </>
            ) : (
              <p className={styles.sectionText}>
                {eligibilityLoaded
                  ? "Only players with completed bookings can review this court."
                  : "Checking completed booking eligibility..."}
              </p>
            )}
          </div>
        </aside>

        <div>
          {showForm && canReview ? (
            <div style={{ marginBottom: 18 }}>
              <BookingReviewForm
                bookingId={getBookingId(eligibleBooking, courtId, userId)}
                courtId={courtId}
                courtName={courtName}
                session={{
                  courtName,
                  startTime: eligibleBooking?.startTime,
                  endTime: eligibleBooking?.endTime,
                  locationName: eligibleBooking?.venueAddress || court?.address,
                }}
                eligible={canReview}
                isCheckoutComplete
                title="Share your court experience"
                subtitle="Main court reviews are available after a completed booking."
                onSubmitted={() => {
                  setShowForm(false);
                  loadReviews();
                }}
              />
            </div>
          ) : null}

          <div className={styles.toolbar}>
            <h3 className={styles.subheading} style={{ marginBottom: 0 }}>Player Reviews</h3>
            <div className={styles.filterRow}>
              <select
                className={styles.filterSelect}
                value={ratingFilter}
                onChange={(event) => {
                  setRatingFilter(event.target.value);
                  setLimit(3);
                }}
              >
                <option value="">All Ratings</option>
                {[5, 4, 3, 2, 1].map((rating) => (
                  <option key={rating} value={rating}>{rating} Stars</option>
                ))}
              </select>

              <select
                className={styles.filterSelect}
                value={sort}
                onChange={(event) => {
                  setSort(event.target.value);
                  setLimit(3);
                }}
              >
                {SORT_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>{option.label}</option>
                ))}
              </select>
            </div>
          </div>

          <div className={styles.reviewList}>
            {reviews.length ? (
              reviews.map((review) => (
                <ReviewCard key={review.id} review={review} onChanged={loadReviews} />
              ))
            ) : (
              <div className={styles.emptyState}>No published reviews match these filters yet.</div>
            )}
          </div>

          {canLoadMore ? (
            <button type="button" className={styles.loadMore} onClick={() => setLimit((value) => value + 3)}>
              Load more reviews
            </button>
          ) : null}
        </div>
      </div>
    </section>
  );
}
