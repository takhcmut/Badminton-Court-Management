import { useEffect, useMemo, useState } from "react";
import {
  CalendarDays,
  CheckCircle2,
  Clock3,
  ImagePlus,
  MapPin,
  ShieldCheck,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import {
  getReviewFormOptions,
  hasUserReviewedBooking,
  submitBookingReview,
} from "../api/reviewApi";
import { uploadCourtImage } from "../../court/api/courtUploadApi";
import { StarRating } from "./StarRating";
import styles from "./ReviewModules.module.css";

const DEFAULT_DETAILED_RATINGS = {
  courtQuality: 0,
  lighting: 0,
  cleanliness: 0,
  staffService: 0,
  amenities: 0,
  valueForMoney: 0,
};

function formatDateTime(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString("en-US", {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function getDurationLabel(session) {
  if (session?.duration) return session.duration;
  if (!session?.startTime || !session?.endTime) return "";

  const start = new Date(session.startTime).getTime();
  const end = new Date(session.endTime).getTime();
  if (!Number.isFinite(start) || !Number.isFinite(end) || end <= start) return "";

  const hours = Math.round(((end - start) / 3600000) * 10) / 10;
  return `${hours} hour${hours === 1 ? "" : "s"}`;
}

export function BookingReviewForm({
  bookingId,
  courtId,
  courtName,
  session,
  eligible = true,
  isCheckoutComplete = true,
  onSubmitted,
  onSkip,
  title = "Your session has ended. How was your experience?",
  subtitle = "We'd love to hear your thoughts to help other players choose confidently.",
}) {
  const navigate = useNavigate();
  const { loggedIn, user } = useAuthSession();
  const { quickTags, detailedRatingLabels } = useMemo(() => getReviewFormOptions(), []);
  const [rating, setRating] = useState(0);
  const [detailedRatings, setDetailedRatings] = useState(DEFAULT_DETAILED_RATINGS);
  const [tags, setTags] = useState([]);
  const [comment, setComment] = useState("");
  const [photos, setPhotos] = useState([]);
  const [uploadingPhotos, setUploadingPhotos] = useState(false);
  const [error, setError] = useState("");
  const [submitted, setSubmitted] = useState(false);
  const [skipped, setSkipped] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [alreadyReviewed, setAlreadyReviewed] = useState(false);

  const userId = getCurrentUserId();
  const sessionTitle = session?.courtName || courtName || "Court session";
  const dateLabel = session?.dateTime || formatDateTime(session?.startTime);
  const durationLabel = getDurationLabel(session);

  useEffect(() => {
    let cancelled = false;

    async function checkDuplicate() {
      if (!bookingId || !userId) {
        setAlreadyReviewed(false);
        return;
      }

      const exists = await hasUserReviewedBooking(bookingId, userId);
      if (!cancelled) {
        setAlreadyReviewed(exists);
      }
    }

    checkDuplicate();
    return () => {
      cancelled = true;
    };
  }, [bookingId, userId]);

  const toggleTag = (tag) => {
    setTags((current) =>
      current.includes(tag)
        ? current.filter((item) => item !== tag)
        : [...current, tag]
    );
  };

  const handleDetailedRatingChange = (key, value) => {
    setDetailedRatings((current) => ({
      ...current,
      [key]: value,
    }));
  };

  const handlePhotosSelected = async (event) => {
    const files = Array.from(event.target.files || []);
    event.target.value = "";
    if (!files.length) return;

    const availableSlots = Math.max(6 - photos.length, 0);
    const selectedFiles = files.slice(0, availableSlots);
    if (!selectedFiles.length) {
      setError("You can upload up to 6 review photos.");
      return;
    }

    setUploadingPhotos(true);
    setError("");

    const uploaded = [];
    for (const file of selectedFiles) {
      const result = await uploadCourtImage(file);
      if (!result?.success || !result?.data?.url) {
        setUploadingPhotos(false);
        setError(result?.message || `Unable to upload ${file.name}.`);
        return;
      }

      uploaded.push({
        name: file.name,
        url: result.data.url,
      });
    }

    setPhotos((current) => [...current, ...uploaded].slice(0, 6));
    setUploadingPhotos(false);
  };

  const handleSubmit = async () => {
    if (!loggedIn) {
      navigate("/login");
      return;
    }

    if (!rating) {
      setError("Overall rating is required.");
      return;
    }

    if (uploadingPhotos) {
      setError("Please wait for review photos to finish uploading.");
      return;
    }

    setSubmitting(true);
    setError("");

    const result = await submitBookingReview({
      bookingId,
      courtId,
      courtName: sessionTitle,
      sessionMeta: [dateLabel, durationLabel].filter(Boolean).join(" - "),
      userId,
      user,
      rating,
      detailedRatings,
      tags,
      comment,
      photoUrls: photos.map((photo) => photo.url),
    });

    setSubmitting(false);

    if (!result?.success) {
      setError(result?.message || "Unable to submit review.");
      return;
    }

    setSubmitted(true);
    setAlreadyReviewed(true);
    onSubmitted?.(result.data);
  };

  const handleSkip = () => {
    setSkipped(true);
    onSkip?.();
  };

  if (!isCheckoutComplete) {
    return (
      <div className={`${styles.notice} ${styles.module}`}>
        <h3 className={styles.noticeTitle}>Review available after checkout</h3>
        <p className={styles.sectionText}>Players can review this session after staff checkout succeeds.</p>
      </div>
    );
  }

  if (!loggedIn) {
    return (
      <div className={`${styles.notice} ${styles.module}`}>
        <h3 className={styles.noticeTitle}>Log in to review your session</h3>
        <p className={styles.sectionText}>Only players with a completed booking can write a review.</p>
        <button type="button" className={styles.primaryButton} onClick={() => navigate("/login")}>
          Log in to review
        </button>
      </div>
    );
  }

  if (!eligible) {
    return (
      <div className={`${styles.notice} ${styles.module}`}>
        <h3 className={styles.noticeTitle}>Review locked</h3>
        <p className={styles.sectionText}>Only players with a completed booking can write a review.</p>
      </div>
    );
  }

  if (submitted || alreadyReviewed) {
    return (
      <div className={`${styles.formShell} ${styles.module}`}>
        <div className={styles.successState}>
          <span className={styles.successIcon}>
            <CheckCircle2 size={34} />
          </span>
          <h3 className={styles.sectionTitle}>{submitted ? "Thanks for your review" : "Review already submitted"}</h3>
          <p className={styles.sectionText}>
            Published reviews can appear on the court detail page once moderation keeps them visible.
          </p>
        </div>
      </div>
    );
  }

  if (skipped) {
    return (
      <div className={`${styles.notice} ${styles.module}`}>
        <h3 className={styles.noticeTitle}>Review skipped for now</h3>
        <p className={styles.sectionText}>You can still submit a review later from your completed bookings.</p>
        <button type="button" className={styles.secondaryButton} onClick={() => setSkipped(false)}>
          Write review
        </button>
      </div>
    );
  }

  return (
    <section className={`${styles.formShell} ${styles.module}`}>
      <div className={styles.formHero}>
        <h2 className={styles.formTitle}>{title}</h2>
        <p className={styles.formSubtitle}>{subtitle}</p>
      </div>

      <div className={styles.formBody}>
        <div className={styles.sessionCard}>
          <span className={styles.sessionIcon}>
            <ShieldCheck size={28} />
          </span>
          <div>
            <h3 className={styles.sessionTitle}>{sessionTitle}</h3>
            <div className={styles.sessionMeta}>
              {dateLabel ? (
                <span className={styles.inlineGroup}>
                  <CalendarDays size={15} />
                  {dateLabel}
                </span>
              ) : null}
              {durationLabel ? (
                <span className={styles.inlineGroup}>
                  <Clock3 size={15} />
                  {durationLabel}
                </span>
              ) : null}
              {session?.locationName ? (
                <span className={styles.inlineGroup}>
                  <MapPin size={15} />
                  {session.locationName}
                </span>
              ) : null}
            </div>
          </div>
        </div>

        <div className={styles.ratingBlock}>
          <h3 className={styles.ratingTitle}>Rate your overall experience</h3>
          <StarRating value={rating} onChange={setRating} size="large" label="Overall rating" />
        </div>

        <div className={styles.divider} />

        <h3 className={styles.subheading}>Detailed Ratings</h3>
        <div className={styles.detailsGrid}>
          {Object.entries(detailedRatingLabels).map(([key, label]) => (
            <div key={key} className={styles.detailRatingRow}>
              <span>{label}</span>
              <StarRating
                value={detailedRatings[key]}
                onChange={(value) => handleDetailedRatingChange(key, value)}
                label={label}
              />
            </div>
          ))}
        </div>

        <div className={styles.divider} />

        <h3 className={styles.subheading}>Quick Tags</h3>
        <div className={styles.tagGrid}>
          {quickTags.map((tag) => (
            <button
              key={tag}
              type="button"
              className={`${styles.tagButton} ${tags.includes(tag) ? styles.tagButtonActive : ""}`}
              onClick={() => toggleTag(tag)}
            >
              {tag}
            </button>
          ))}
        </div>

        <div className={styles.divider} />

        <textarea
          className={styles.textarea}
          value={comment}
          onChange={(event) => setComment(event.target.value)}
          placeholder="Share your experience with other players..."
        />

        <div className={styles.divider} />

        <div className={styles.uploadBox}>
          <label className={styles.uploadLabel}>
            <ImagePlus className={styles.uploadIcon} size={30} />
            <strong>Add photos of your session</strong>
            <span className={styles.muted}>
              {uploadingPhotos ? "Uploading photos..." : "Drag and drop or click to browse"}
            </span>
            <input className={styles.fileInput} type="file" multiple accept="image/*" onChange={handlePhotosSelected} />
          </label>
        </div>

        {photos.length ? (
          <div className={styles.uploadPreviewGrid}>
            {photos.map((photo, index) => (
              <a
                className={styles.uploadPreviewLink}
                key={`${photo.url}-${index}`}
                href={photo.url}
                target="_blank"
                rel="noreferrer"
                aria-label={`Open uploaded review photo ${index + 1}`}
              >
                <img
                  className={styles.uploadPreviewImage}
                  src={photo.url}
                  alt={`Uploaded review photo ${index + 1}`}
                />
                <span>{photo.name}</span>
              </a>
            ))}
          </div>
        ) : null}

        {error ? <div className={`${styles.alert} ${styles.alertError}`}>{error}</div> : null}
      </div>

      <div className={styles.formFooter}>
        <div className={styles.formActions}>
          <button type="button" className={styles.ghostButton} onClick={handleSkip}>
            Skip for now
          </button>
          <button type="button" className={styles.primaryButton} disabled={submitting || uploadingPhotos} onClick={handleSubmit}>
            {submitting ? "Submitting..." : "Submit review"}
          </button>
        </div>
      </div>
    </section>
  );
}
