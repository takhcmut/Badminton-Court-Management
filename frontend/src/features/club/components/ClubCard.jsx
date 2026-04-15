import { MapPin, Users } from "lucide-react";
import { getClubImageUrl } from "../../../shared/utils/media";
import { ClubSkillBadge } from "./ClubSkillBadge";
import styles from "./ClubCard.module.css";

export function ClubCard({ club, onView }) {
  const imageUrl = getClubImageUrl(club?.imageUrl);
  const location = [club?.district, club?.city].filter(Boolean).join(", ");

  return (
    <article className={styles.card}>
      <img className={styles.image} src={imageUrl} alt={club?.name || "Club"} loading="lazy" />

      <div className={styles.body}>
        <h3 className={styles.title}>{club?.name || "Club"}</h3>
        <p className={styles.description}>{club?.description || "No description provided."}</p>

        <div className={styles.metaRow}>
          <span className={styles.metaItem}>
            <MapPin className={styles.metaIcon} />
            {location || "Location TBD"}
          </span>

          <span className={styles.metaItem}>
            <Users className={styles.metaIcon} />
            {Number(club?.memberCount || 0)} members
          </span>
        </div>

        <div className={styles.footer}>
          <ClubSkillBadge skillLevel={club?.skillLevel} />

          <button type="button" className={styles.button} onClick={() => onView?.(club)}>
            View Details
          </button>
        </div>
      </div>
    </article>
  );
}
