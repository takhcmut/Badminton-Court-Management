import React, { useMemo } from "react";
import { FaLocationDot, FaStar } from "react-icons/fa6";
import styles from "../pages/CourtListPage.module.css";
import { formatVndCompact } from "../../../shared/utils/formatters";

const AMENITY_LABELS = [
  { key: "air_conditioned", label: "Air Conditioned" },
  { key: "parking", label: "Parking" },
  { key: "shower", label: "Shower" },
  { key: "cafeteria", label: "Cafeteria" },
  { key: "locker_room", label: "Locker Room" },
];

function buildTags(amenities = {}) {
  const enabled = AMENITY_LABELS.filter((a) => Boolean(amenities?.[a.key])).map((a) => a.label);
  const shown = enabled.slice(0, 3);
  const rest = enabled.length - shown.length;
  return { shown, rest };
}

function pickFromPrice(court) {
  const v =
    court?.minPricePerHour ??
    court?.baseHourlyRate ??
    court?.maxPricePerHour ??
    0;
  return Number(v) || 0;
}

const STATUS_META = {
  ACTIVE: { label: "ACTIVE", cls: "statusActive" },
  INACTIVE: { label: "INACTIVE", cls: "statusInactive" },
  MAINTENANCE: { label: "MAINTENANCE", cls: "statusMaintenance" },
};

function getStatusMeta(status) {
  const key = String(status || "").toUpperCase();
  return STATUS_META[key] || { label: key || "UNKNOWN", cls: "statusUnknown" };
}

export function CourtCard({ court, onBook }) {
  const photoUrl = court?.coverPhotoUrl;

  const tags = useMemo(() => buildTags(court?.amenities), [court?.amenities]);

  const rating = Number(court?.rating ?? 0);
  const totalReviews = Number(court?.totalReviews ?? 0);

  const fromPrice = pickFromPrice(court);
  const addressText = [
    court?.addressLine,
    court?.district,
  ].filter(Boolean).join(", ");
  const st = getStatusMeta(court?.status);
  const canBook = String(court?.status || "").toUpperCase() === "ACTIVE";

  return (
    <article className={styles.card}>
      <div className={styles.cardImgWrapper}>
        <img
          src={
            photoUrl ||
            "https://images.unsplash.com/photo-1521412644187-c49fa049e84d?q=80&w=1600&auto=format&fit=crop"
          }
          alt={court?.name || "Court"}
          className={styles.cardImg}
          loading="lazy"
        />

        <span className={`${styles.statusBadge} ${styles[st.cls]}`}>{st.label}</span>
      </div>

      <div className={styles.cardBody}>
        <h3 className={styles.cardTitle}>{court?.name}</h3>

        <div className={styles.cardAddress}>
          <FaLocationDot className={styles.addrIcon} />
          <span className={styles.addrText}>{addressText || "—"}</span>
        </div>

        <div className={styles.cardRating}>
          <FaStar className={styles.star} />
          <span>{rating.toFixed(1)}</span>
          <span className={styles.reviewCount}>({totalReviews} reviews)</span>
        </div>

        <div className={styles.tags}>
          {tags.shown.map((t) => (
            <span key={t} className={styles.tag}>
              {t}
            </span>
          ))}
          {tags.rest > 0 && <span className={styles.tag}>+{tags.rest}</span>}

          {tags.shown.length === 0 && tags.rest === 0 && Number.isFinite(court?.amenitiesCount) && (
            <span className={styles.tag}>{court.amenitiesCount} amenities</span>
          )}
        </div>

        <div className={styles.cardFooter}>
          <div>
            <span className={styles.priceLabel}>From</span>
            <span className={styles.priceValue}>
              {formatVndCompact(fromPrice)}
              <span className={styles.priceUnit}>/hour</span>
            </span>
          </div>

          <button
            type="button"
            className={`${styles.btnBook} ${canBook ? styles.btnBookActive : styles.btnBookDisabled}`}
            disabled={!canBook}
            title={!canBook ? "Court is not available for booking" : "Book now"}
            onClick={() => {
              if (!canBook) return;
              onBook?.(court);
            }}
          >
            Book Now
          </button>
        </div>
      </div>
    </article>
  );
}