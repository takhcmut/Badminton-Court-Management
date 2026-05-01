import { useRef, useState } from "react";
import {
  Eye,
  EyeOff,
  Images,
  MessageCircle,
  Pin,
  PinOff,
  Send,
  ThumbsUp,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import { markReviewHelpful } from "../api/reviewApi";
import {
  buildReviewDetailRows,
  buildReviewPhotoItems,
  formatReviewSessionMeta,
} from "../utils/reviewFormatting";
import { ReviewReplyComposer } from "./ReviewReplyComposer";
import { ReviewReplyThread } from "./ReviewReplyThread";
import { StarRating } from "./StarRating";
import styles from "./ReviewModules.module.css";

function getInitial(name) {
  return String(name || "U").trim().charAt(0).toUpperCase();
}

function formatDate(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
}

export function ReviewCard({
  review,
  mode = "public",
  onChanged,
  onPin,
  onVisibility,
  onOwnerReply,
}) {
  const navigate = useNavigate();
  const { loggedIn } = useAuthSession();
  const [replyOpen, setReplyOpen] = useState(false);
  const [helpfulCountOverride, setHelpfulCountOverride] = useState(null);
  const [helpfulByCurrentUserOverride, setHelpfulByCurrentUserOverride] = useState(null);
  const [helpfulPending, setHelpfulPending] = useState(false);
  const [ownerReplyText, setOwnerReplyText] = useState(review?.ownerReply?.message || "");
  const [ownerReplyOpen, setOwnerReplyOpen] = useState(false);
  const [busyAction, setBusyAction] = useState("");
  const [message, setMessage] = useState("");
  const helpfulLockRef = useRef(false);

  const isOwnerMode = mode === "owner";
  const status = review?.status || "published";
  const helpfulCount = helpfulCountOverride ?? Number(review?.helpfulCount || 0);
  const helpfulByCurrentUser = helpfulByCurrentUserOverride ?? Boolean(review?.helpfulByCurrentUser);
  const detailedRatingRows = buildReviewDetailRows(review?.detailedRatings);
  const photoItems = buildReviewPhotoItems(review?.photoUrls);

  const handleHelpful = async () => {
    if (!loggedIn) {
      navigate("/login");
      return;
    }
    if (helpfulLockRef.current || helpfulPending || helpfulByCurrentUser) return;

    helpfulLockRef.current = true;
    setHelpfulPending(true);
    let result;
    try {
      result = await markReviewHelpful(review.id, getCurrentUserId());
    } finally {
      helpfulLockRef.current = false;
      setHelpfulPending(false);
    }
    if (result?.success) {
      setHelpfulCountOverride(Number(result.data?.helpfulCount || 0));
      setHelpfulByCurrentUserOverride(Boolean(result.data?.helpfulByCurrentUser));
      onChanged?.();
      return;
    }

    setHelpfulCountOverride(null);
    setHelpfulByCurrentUserOverride(null);
    setMessage(result?.message || "Unable to update helpful count.");
  };

  const runOwnerAction = async (key, action) => {
    setBusyAction(key);
    setMessage("");
    const result = await action();
    setBusyAction("");

    if (!result?.success) {
      setMessage(result?.message || "Action failed.");
      return;
    }

    onChanged?.();
  };

  const handleOwnerReply = async () => {
    await runOwnerAction("reply", () => onOwnerReply?.(review.id, ownerReplyText));
    setOwnerReplyOpen(false);
  };

  return (
    <article className={`${styles.reviewCard} ${review?.isPinned ? styles.reviewCardPinned : ""}`}>
      {review?.isPinned ? <div className={styles.pinnedRibbon}>Top Review</div> : null}

      <div className={styles.reviewTop}>
        <div className={styles.inlineGroup}>
          <span className={styles.avatar}>
            {review?.userAvatarUrl ? <img src={review.userAvatarUrl} alt="" /> : getInitial(review?.userName)}
          </span>
          <div>
            <div className={styles.reviewerName}>{review?.userName || "Player"}</div>
            <div className={styles.reviewMeta}>
              <span>{review?.courtName || "Court"}</span>
              {review?.sessionMeta ? <span>{formatReviewSessionMeta(review.sessionMeta)}</span> : null}
              <span>{formatDate(review?.createdAt)}</span>
            </div>
          </div>
        </div>

        {isOwnerMode ? (
          <div className={styles.managementActions}>
            <span className={`${styles.statusBadge} ${status === "published" ? styles.statusPublished : styles.statusHidden}`}>
              {status === "published" ? "Published" : "Hidden"}
            </span>
            {review?.isPinned ? <span className={styles.statusBadge}>Pinned</span> : null}
          </div>
        ) : null}
      </div>

      <div style={{ marginTop: 12 }}>
        <StarRating value={review?.rating} readOnly />
      </div>

      {review?.comment ? <p className={styles.reviewText}>{review.comment}</p> : null}

      {Array.isArray(review?.tags) && review.tags.length ? (
        <div className={styles.pillRow}>
          {review.tags.map((tag) => (
            <span className={styles.pill} key={tag}>{tag}</span>
          ))}
        </div>
      ) : null}

      {detailedRatingRows.length ? (
        <section className={styles.detailSummary} aria-label="Detailed ratings">
          <h4 className={styles.detailSummaryTitle}>Detailed ratings</h4>
          <div className={styles.detailSummaryGrid}>
            {detailedRatingRows.map((row) => (
              <div className={styles.detailSummaryRow} key={row.key}>
                <span>{row.label}</span>
                <span className={styles.detailSummaryValue}>{row.value}/5</span>
              </div>
            ))}
          </div>
        </section>
      ) : null}

      {photoItems.length ? (
        <div className={styles.reviewPhotoGrid} aria-label="Review photos">
          {photoItems.map((item, index) => (
            <a
              className={styles.reviewPhotoLink}
              key={item.url}
              href={item.url}
              target="_blank"
              rel="noreferrer"
              aria-label={`Open review photo ${index + 1}`}
            >
              <img
                className={styles.reviewPhotoThumb}
                src={item.url}
                alt={`Review photo ${index + 1}`}
                loading="lazy"
                onError={(event) => {
                  event.currentTarget.style.display = "none";
                  event.currentTarget.nextElementSibling?.classList.add(styles.reviewPhotoFallbackVisible);
                }}
              />
              <span className={styles.reviewPhotoFallback}>
                <Images size={14} />
                Photo {index + 1}
              </span>
            </a>
          ))}
        </div>
      ) : null}

      <ReviewReplyThread replies={review?.replies || []} ownerReply={review?.ownerReply} />

      {!isOwnerMode ? (
        <>
          <div className={styles.reviewActions}>
            <button
              type="button"
              className={styles.outlineButton}
              onClick={handleHelpful}
              disabled={helpfulPending || helpfulByCurrentUser}
              aria-pressed={helpfulByCurrentUser}
            >
              <ThumbsUp size={16} />
              {helpfulPending ? "Saving..." : `Helpful (${helpfulCount})`}
            </button>
            <button type="button" className={styles.outlineButton} onClick={() => setReplyOpen((value) => !value)}>
              <MessageCircle size={16} />
              Reply ({review?.replyCount || 0})
            </button>
          </div>
          {replyOpen ? <ReviewReplyComposer reviewId={review.id} onReply={onChanged} /> : null}
        </>
      ) : (
        <>
          <div className={styles.reviewActions}>
            <button
              type="button"
              className={styles.outlineButton}
              disabled={busyAction === "pin"}
              onClick={() => runOwnerAction("pin", () => onPin?.(review.id))}
            >
              {review?.isPinned ? <PinOff size={16} /> : <Pin size={16} />}
              {review?.isPinned ? "Unpin" : "Pin"}
            </button>
            <button
              type="button"
              className={styles.outlineButton}
              disabled={busyAction === "visibility"}
              onClick={() =>
                runOwnerAction("visibility", () =>
                  onVisibility?.(review.id, status === "published" ? "hidden" : "published")
                )
              }
            >
              {status === "published" ? <EyeOff size={16} /> : <Eye size={16} />}
              {status === "published" ? "Hide" : "Unhide"}
            </button>
            <button type="button" className={styles.outlineButton} onClick={() => setOwnerReplyOpen((value) => !value)}>
              <Send size={16} />
              {review?.ownerReply ? "Edit reply" : "Reply"}
            </button>
          </div>

          {ownerReplyOpen ? (
            <div className={styles.composer}>
              <textarea
                className={styles.textarea}
                value={ownerReplyText}
                onChange={(event) => setOwnerReplyText(event.target.value)}
                rows={3}
                placeholder="Write an owner response..."
              />
              <div className={styles.formActions}>
                <button type="button" className={styles.secondaryButton} onClick={() => setOwnerReplyOpen(false)}>
                  Cancel
                </button>
                <button
                  type="button"
                  className={styles.primaryButton}
                  disabled={busyAction === "reply" || !ownerReplyText.trim()}
                  onClick={handleOwnerReply}
                >
                  {busyAction === "reply" ? "Saving..." : "Save reply"}
                </button>
              </div>
            </div>
          ) : null}
        </>
      )}

      {message ? <div className={`${styles.alert} ${styles.alertInfo}`}>{message}</div> : null}
    </article>
  );
}
