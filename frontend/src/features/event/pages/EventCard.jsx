import { CalendarDays, MapPin, Users } from "lucide-react";
import { Link } from "react-router-dom";
import { EventNotificationSubscribe } from "../components/EventNotificationSubscribe";
import styles from "./EventPages.module.css";
import { eventTypeLabel, formatDateTime, statusLabel } from "./eventViewUtils";

export function EventCard({ event }) {
  const type = eventTypeLabel(event.eventType);
  const isTraining = type.toLowerCase().includes("training");
  const status = statusLabel(event.status);
  const isCancelled = status.toLowerCase().includes("cancel");

  return (
    <article className={styles.eventCard}>
      <Link className={styles.eventCardLink} to={`/events/${event.id}`}>
      <div className={styles.eventBanner} />
      <div className={styles.eventCardBody}>
        <div className={styles.badges}>
          <span className={`${styles.badge} ${isTraining ? styles.badgeTraining : styles.badgeTournament}`}>
            {type}
          </span>
          <span className={`${styles.badge} ${isCancelled ? styles.badgeCancelled : styles.badgeUpcoming}`}>
            {status}
          </span>
        </div>
        <h3 className={styles.cardTitle}>{event.title}</h3>
        <div className={styles.muted}>by {event.organizerName || "Court Booking"}</div>
        <div className={styles.cardMeta}>
          <CalendarDays size={15} />
          <span>{formatDateTime(event.startDatetime)}</span>
        </div>
        <div className={styles.cardMeta}>
          <MapPin size={15} />
          <span>{event.location}</span>
        </div>
      </div>
      </Link>
      <div className={styles.eventCardFooter}>
        <span className={styles.cardMeta}>
          <Users size={15} />
          {event.spotsLeft ?? 0} spots left
        </span>
        <span>{event.registeredCount ?? 0}/{event.capacity ?? 0}</span>
        <EventNotificationSubscribe eventId={event.id} compact />
      </div>
    </article>
  );
}
