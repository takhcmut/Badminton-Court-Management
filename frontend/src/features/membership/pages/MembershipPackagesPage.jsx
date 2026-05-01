import { useEffect, useMemo, useState } from "react";
import { CheckCircle2 } from "lucide-react";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  cancelMembershipSubscription,
  getMembershipPackages,
  getMyMembershipSubscriptions,
  subscribeMembershipPackage,
} from "../api/membershipPackageApi";
import styles from "../../event/pages/EventPages.module.css";

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

export function MembershipPackagesPage() {
  const [packages, setPackages] = useState([]);
  const [subscriptions, setSubscriptions] = useState([]);
  const [busyPackageId, setBusyPackageId] = useState(null);
  const [error, setError] = useState("");

  const activePackageIds = useMemo(() => {
    return new Set(
      subscriptions
        .filter((subscription) => subscription.status === "ACTIVE")
        .map((subscription) => subscription.packageId)
    );
  }, [subscriptions]);

  const subscriptionByPackageId = useMemo(() => {
    const byPackage = new Map();
    subscriptions.forEach((subscription) => {
      const existing = byPackage.get(subscription.packageId);
      if (!existing || ["ACTIVE", "PENDING"].includes(subscription.status)) {
        byPackage.set(subscription.packageId, subscription);
      }
    });
    return byPackage;
  }, [subscriptions]);

  const activeSubscription = useMemo(() => {
    return subscriptions.find((subscription) => subscription.status === "ACTIVE") || null;
  }, [subscriptions]);

  const load = async () => {
    const [packageResult, subscriptionResult] = await Promise.all([
      getMembershipPackages(),
      getMyMembershipSubscriptions(),
    ]);
    setPackages(packageResult.data || []);
    setSubscriptions(subscriptionResult.data || []);
    setError(packageResult.success ? "" : packageResult.message || "Could not load membership packages");
  };

  useEffect(() => {
    let ignore = false;
    Promise.all([
      getMembershipPackages(),
      getMyMembershipSubscriptions(),
    ]).then(([packageResult, subscriptionResult]) => {
      if (ignore) return;
      setPackages(packageResult.data || []);
      setSubscriptions(subscriptionResult.data || []);
      setError(packageResult.success ? "" : packageResult.message || "Could not load membership packages");
    });
    return () => {
      ignore = true;
    };
  }, []);

  const subscribe = async (packageId) => {
    setBusyPackageId(packageId);
    const result = await subscribeMembershipPackage(packageId);
    setBusyPackageId(null);
    if (!result.success) {
      setError(result.message || "Could not subscribe to this package");
      return;
    }
    if (result.data?.paymentUrl) {
      window.location.assign(result.data.paymentUrl);
      return;
    }
    await load();
  };

  const cancelSubscription = async (subscriptionId) => {
    setBusyPackageId(subscriptionId);
    const result = await cancelMembershipSubscription(subscriptionId);
    setBusyPackageId(null);
    if (!result.success) {
      setError(result.message || "Could not cancel this membership");
      return;
    }
    await load();
  };

  return (
    <div className={styles.page}>
      <CourtHeader navSection="membership" />
      <main className={styles.main}>
        <h1 className={styles.pageTitle}>Membership Packages</h1>
        <p className={styles.subtitle}>Choose a package to unlock booking discounts.</p>
        {error ? <p className={styles.error}>{error}</p> : null}

        <div className={styles.cardsGrid}>
          {packages.map((item) => {
            const active = activePackageIds.has(item.id);
            const subscription = subscriptionByPackageId.get(item.id);
            const pending = subscription?.status === "PENDING";
            const blockedByOtherActive = activeSubscription && activeSubscription.packageId !== item.id;
            return (
              <section className={styles.eventCard} key={item.id}>
                <div className={styles.eventCardBody}>
                  <h2 className={styles.cardTitle}>{item.name}</h2>
                  <p className={styles.description}>{item.description || "Court booking membership package."}</p>
                  <div className={styles.statusList}>
                    <div className={styles.statusRow}><span>Price</span><strong>{formatPrice(item.price)}</strong></div>
                    <div className={styles.statusRow}><span>Duration</span><strong>{item.durationDays} days</strong></div>
                    <div className={styles.statusRow}><span>Discount</span><strong>{item.discountPercent}%</strong></div>
                    {subscription ? <div className={styles.statusRow}><span>Status</span><strong>{subscription.status}</strong></div> : null}
                  </div>
                  {active || pending ? (
                    <button
                      className={styles.secondaryButton}
                      type="button"
                      onClick={() => cancelSubscription(subscription.id)}
                      disabled={busyPackageId === subscription.id}
                      style={{ width: "100%", marginTop: 18 }}
                    >
                      {active ? <CheckCircle2 size={16} /> : null}
                      {busyPackageId === subscription.id ? "Cancelling..." : active ? "Unsubscribe" : "Cancel pending"}
                    </button>
                  ) : (
                    <button
                      className={styles.primaryButton}
                      type="button"
                      onClick={() => subscribe(item.id)}
                      disabled={blockedByOtherActive || busyPackageId === item.id}
                      style={{ width: "100%", marginTop: 18 }}
                    >
                      {busyPackageId === item.id ? "Processing..." : Number(item.price || 0) > 0 ? "Start payment" : "Subscribe"}
                    </button>
                  )}
                </div>
              </section>
            );
          })}
        </div>
      </main>
      <CourtFooter />
    </div>
  );
}
