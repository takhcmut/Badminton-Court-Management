import { useEffect, useState } from "react";
import { Star } from "lucide-react";
import { getMembershipSnapshot } from "../api/loyaltyApi";
import { TierPath } from "./TierPath";
import { TierProgressCard } from "./TierProgressCard";
import { XPActivityList } from "./XPActivityList";
import styles from "./LoyaltyModules.module.css";

export function MembershipLoyaltySection() {
  const [snapshot, setSnapshot] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadMembership() {
      setLoading(true);
      setError("");
      const result = await getMembershipSnapshot();
      if (cancelled) return;

      if (!result?.success) {
        setError(result?.message || "Unable to load membership progress.");
        setSnapshot(null);
      } else {
        setSnapshot(result.data);
      }
      setLoading(false);
    }

    loadMembership();
    return () => {
      cancelled = true;
    };
  }, []);

  const currentTier = snapshot?.progress?.currentTier;

  return (
    <section className={styles.loyalty}>
      <div className={styles.header}>
        <h2 className={styles.title}>Player Progress</h2>
        <p className={styles.subtitle}>
          Earn XP from bookings, reviews, event check-ins, and helpful activity. This progress is separate from paid membership packages.
        </p>
      </div>

      {loading ? <div className={styles.panel}>Loading player progress...</div> : null}
      {error ? <div className={styles.panel}>{error}</div> : null}

      {!loading && snapshot ? (
        <>
          <TierProgressCard totalXp={snapshot.totalXp} progress={snapshot.progress} />

          <div className={styles.grid}>
            <section className={styles.panel}>
              <h3 className={styles.panelTitle}>
                <Star size={20} />
                Progress Perks
              </h3>
              <div className={styles.perkGrid}>
                {(currentTier?.perks || []).map((perk) => (
                  <article key={perk} className={styles.perkCard}>
                    <h4 className={styles.perkTitle}>{perk}</h4>
                    <p className={styles.subtitle}>Unlocked with {currentTier.tier} progress status.</p>
                  </article>
                ))}
              </div>
            </section>

            <XPActivityList activities={snapshot.activities} />
          </div>

          <TierPath tiers={snapshot.tiers} currentTier={currentTier} totalXp={snapshot.totalXp} />
        </>
      ) : null}
    </section>
  );
}
