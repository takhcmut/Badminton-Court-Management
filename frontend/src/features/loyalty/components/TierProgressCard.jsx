import { Sparkles } from "lucide-react";
import styles from "./LoyaltyModules.module.css";

export function TierProgressCard({ totalXp, progress }) {
  const currentTier = progress?.currentTier;
  const nextTier = progress?.nextTier;

  return (
    <section className={styles.progressCard}>
      <div className={styles.badgeIcon}>
        <Sparkles size={56} />
        <span className={styles.tierBadge}>{currentTier?.tier || "Starter"}</span>
      </div>

      <div>
        <h3 className={styles.progressTitle}>{currentTier?.tier || "Starter"}</h3>
        <p className={styles.progressText}>
          {nextTier ? (
            <>
              You are {progress.xpToNextTier} XP away from <strong>{nextTier.tier}</strong>.
            </>
          ) : (
            "You have reached the highest player progress tier."
          )}
        </p>

        <div className={styles.progressMeta}>
          <span>
            <span className={styles.xpHighlight}>{totalXp}</span>
            {nextTier ? ` / ${nextTier.minXp} XP` : " XP"}
          </span>
          <span>{progress?.progress || 0}%</span>
        </div>

        <div className={styles.progressTrack} aria-label="Player progress XP">
          <div className={styles.progressFill} style={{ width: `${progress?.progress || 0}%` }} />
        </div>
      </div>
    </section>
  );
}
