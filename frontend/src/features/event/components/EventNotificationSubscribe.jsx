import { useEffect, useMemo, useState } from "react";
import { Bell, BellRing, Settings2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import {
  defaultEventNotificationOptions,
  getEventNotificationSubscription,
  subscribeToEventNotifications,
  unsubscribeFromEventNotifications,
} from "../api/eventNotificationApi";
import styles from "./EventNotificationSubscribe.module.css";

const OPTION_LABELS = {
  oneDayBefore: "Reminder 1 day before event start",
  oneHourBefore: "Reminder 1 hour before event start",
  registrationOpens: "When registration opens",
  eventChanges: "When event changes",
  slotAvailable: "When a slot becomes available",
};

export function EventNotificationSubscribe({ eventId, compact = false }) {
  const navigate = useNavigate();
  const { loggedIn } = useAuthSession();
  const [subscription, setSubscription] = useState(null);
  const [options, setOptions] = useState(defaultEventNotificationOptions);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadSubscription() {
      const result = await getEventNotificationSubscription(eventId);
      if (cancelled) return;

      const nextSubscription = result?.data || null;
      setSubscription(nextSubscription);
      setOptions(nextSubscription?.options || defaultEventNotificationOptions);
    }

    loadSubscription();
    return () => {
      cancelled = true;
    };
  }, [eventId]);

  const isSubscribed = Boolean(subscription?.subscribed);
  const buttonLabel = useMemo(() => {
    if (compact) return isSubscribed ? "Subscribed" : "Notify me";
    if (!isSubscribed) return "Notify me";
    return "Manage notifications";
  }, [compact, isSubscribed]);

  const requireLogin = () => {
    if (loggedIn) return false;
    navigate("/login");
    return true;
  };

  const handleSave = async (event) => {
    event?.preventDefault?.();
    event?.stopPropagation?.();

    if (requireLogin()) return;

    setBusy(true);
    setMessage("");
    setError("");

    const result = await subscribeToEventNotifications(eventId, options);
    setBusy(false);

    if (!result?.success) {
      setError(result?.message || "Unable to save event notifications.");
      return;
    }

    setSubscription(result.data);
    setOptions(result.data.options);
    setMessage(isSubscribed ? "Notification preferences updated." : "Subscribed to event notifications.");
  };

  const handleUnsubscribe = async (event) => {
    event?.preventDefault?.();
    event?.stopPropagation?.();

    if (requireLogin()) return;

    setBusy(true);
    setMessage("");
    setError("");

    const result = await unsubscribeFromEventNotifications(eventId);
    setBusy(false);

    if (!result?.success) {
      setError(result?.message || "Unable to unsubscribe.");
      return;
    }

    setSubscription(result.data || { subscribed: false, options });
    setOptions(result.data?.options || options);
    setMessage("Event notifications turned off.");
  };

  const toggleOption = (key) => {
    setOptions((current) => ({
      ...current,
      [key]: !current[key],
    }));
  };

  if (compact) {
    return (
      <button
        type="button"
        className={`${styles.compact} ${isSubscribed ? styles.subscribed : ""}`}
        onClick={isSubscribed ? handleUnsubscribe : handleSave}
        disabled={busy}
      >
        {isSubscribed ? <BellRing size={15} /> : <Bell size={15} />}
        {busy ? "Saving..." : buttonLabel}
      </button>
    );
  }

  return (
    <section className={styles.panel}>
      <div className={styles.heading}>
        {isSubscribed ? <BellRing size={18} color="#047857" /> : <Bell size={18} color="#047857" />}
        <h3 className={styles.title}>Event notifications</h3>
      </div>

      <p className={styles.text}>Choose the reminders and event updates you want for this event.</p>

      <div className={styles.options}>
        {Object.entries(OPTION_LABELS).map(([key, label]) => (
          <label className={styles.optionRow} key={key}>
            <span>{label}</span>
            <input
              className={styles.checkbox}
              type="checkbox"
              checked={Boolean(options[key])}
              onChange={() => toggleOption(key)}
            />
          </label>
        ))}
      </div>

      <div className={styles.actions}>
        <button type="button" className={styles.primaryButton} onClick={handleSave} disabled={busy}>
          <Settings2 size={16} />
          {busy ? "Saving..." : buttonLabel}
        </button>

        {isSubscribed ? (
          <button type="button" className={styles.secondaryButton} onClick={handleUnsubscribe} disabled={busy}>
            Unsubscribe
          </button>
        ) : null}
      </div>

      {message ? <div className={styles.message}>{message}</div> : null}
      {error ? <div className={`${styles.message} ${styles.error}`}>{error}</div> : null}
    </section>
  );
}
