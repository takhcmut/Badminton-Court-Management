import React, { useMemo } from "react";
import { FaLocationDot, FaStar } from "react-icons/fa6";
import styles from "../pages/CourtListPage.module.css";
import { formatAddress, formatVndCompact } from "../../../shared/utils/formatters";

const AMENITY_LABELS = [
  { key: "air_conditioned", label: "Air Conditioned" },
  { key: "parking", label: "Parking" },
  { key: "shower", label: "Shower" },
  { key: "cafeteria", label: "Cafeteria" },
  { key: "locker_room", label: "Locker Room" },
];

function buildTags(amenities = {}) {
  const enabled = AMENITY_LABELS.filter((a) => Boolean(amenities[a.key])).map((a) => a.label);
  const shown = enabled.slice(0, 3);
  const rest = enabled.length - shown.length;
  return { shown, rest };
}

export function CourtCard({ court, onBook }) {
  const photoUrl = court?.photos?.slice().sort((a, b) => a.sort_order - b.sort_order)?.[0]?.url;

  const tags = useMemo(() => buildTags(court.amenities), [court.amenities]);

  return (
    <article className={styles.card}>
      <div className={styles.cardImgWrapper}>
        <img
          src={
            photoUrl ||
            "https://images.unsplash.com/photo-1521412644187-c49fa049e84d?q=80&w=1600&auto=format&fit=crop"
          }
          alt={court.name}
          className={styles.cardImg}
          loading="lazy"
        />
      </div>

      <div className={styles.cardBody}>
        <h3 className={styles.cardTitle}>{court.name}</h3>

        <div className={styles.cardAddress}>
          <FaLocationDot />
          <span>{formatAddress(court)}</span>
        </div>

        <div className={styles.cardRating}>
          <FaStar className={styles.star} />
          <span>{Number(court.rating_avg || 0).toFixed(1)}</span>
          <span className={styles.reviewCount}>({court.review_count || 0} reviews)</span>
        </div>

        <div className={styles.tags}>
          {tags.shown.map((t) => (
            <span key={t} className={styles.tag}>
              {t}
            </span>
          ))}
          {tags.rest > 0 && <span className={styles.tag}>+{tags.rest}</span>}
        </div>

        <div className={styles.cardFooter}>
          <div>
            <span className={styles.priceLabel}>From</span>
            <span className={styles.priceValue}>
              {formatVndCompact(court.hourly_rate)}
              <span className={styles.priceUnit}>/hour</span>
            </span>
          </div>

          <button type="button" className={styles.btnBook} onClick={() => onBook(court)}>
            Book Now
          </button>
        </div>
      </div>
    </article>
  );
}
