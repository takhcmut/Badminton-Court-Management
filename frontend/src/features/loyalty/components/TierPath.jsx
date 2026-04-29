import { CheckCircle2, Lock, Target } from "lucide-react";
import styles from "./LoyaltyModules.module.css";

function getTierState(tier, currentTier, totalXp) {
  if (tier.tier === currentTier?.tier) return "current";
  if (totalXp >= tier.minXp) return "completed";
  return "locked";
}

export function TierPath({ tiers = [], currentTier, totalXp }) {
  return (
    <section className={styles.path}>
      <h3 className={styles.panelTitle}>Tier Path</h3>
      <div className={styles.tierGrid}>
        {tiers.map((tier, index) => {
          const state = getTierState(tier, currentTier, totalXp);
          const nextTier = tiers[index + 1];
          const range = nextTier ? `${tier.minXp} - ${nextTier.minXp - 1} XP` : `${tier.minXp}+ XP`;

          return (
            <article
              key={tier.tier}
              className={`${styles.tierCard} ${
                state === "current"
                  ? styles.tierCurrent
                  : state === "completed"
                  ? styles.tierCompleted
                  : styles.tierLocked
              }`}
            >
              {state === "current" ? <span className={styles.currentFlag}>CURRENT</span> : null}
              <span className={styles.tierState}>
                {state === "completed" ? <CheckCircle2 size={20} /> : state === "locked" ? <Lock size={20} /> : null}
              </span>
              <div className={styles.tierIcon}>
                <Target size={24} />
              </div>
              <h4 className={styles.tierName}>{tier.tier}</h4>
              <div className={styles.tierRange}>{range}</div>
              <div className={styles.tierPerk}>{tier.perks?.[0]}</div>
            </article>
          );
        })}
      </div>
    </section>
  );
}
