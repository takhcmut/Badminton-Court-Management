import { useEffect, useState } from "react";
import { ArrowLeft, CalendarDays, Clock, Edit3, MapPin, Trophy, Users } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  cancelEvent,
  cancelRegistration,
  getEventDetail,
  joinEvent,
} from "../api/eventApi";
import { EventNotificationSubscribe } from "../components/EventNotificationSubscribe";
import styles from "./EventPages.module.css";
import { eventTypeLabel, formatEventDate, formatEventTime, statusLabel } from "./eventViewUtils";

export function EventDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [event, setEvent] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let ignore = false;
    getEventDetail(id).then((res) => {
      if (ignore) return;
      setEvent(res.data);
      setError(res.success ? "" : res.message || "Could not load event");
    });
    return () => {
      ignore = true;
    };
  }, [id]);

  const handleJoin = async () => {
    setBusy(true);
    const res = await joinEvent(id);
    setBusy(false);
    if (res.success) setEvent(res.data);
    else setError(res.message || "Could not join event");
  };

  const handleCancelRegistration = async () => {
    setBusy(true);
    const res = await cancelRegistration(id);
    setBusy(false);
    if (res.success) setEvent(res.data);
    else setError(res.message || "Could not cancel registration");
  };

  const handleCancelEvent = async () => {
    if (!window.confirm("Cancel this event?")) return;
    setBusy(true);
    const res = await cancelEvent(id);
    setBusy(false);
    if (res.success) setEvent(res.data);
    else setError(res.message || "Could not cancel event");
  };

  if (!event) {
    return (
      <div className={styles.page}>
        <CourtHeader navSection="events" />
        <main className={styles.main}>{error || "Loading..."}</main>
        <CourtFooter />
      </div>
    );
  }

  const type = eventTypeLabel(event.eventType);
  const status = statusLabel(event.status);
  const isTraining = type.toLowerCase().includes("training");
  const isCancelled = status.toLowerCase().includes("cancel");
  const participants = Array.isArray(event.participants) ? event.participants : [];

  return (
    <div className={styles.page}>
      <CourtHeader navSection="events" />
      <main className={styles.main}>
        <button type="button" className={styles.backLink} onClick={() => navigate("/events")}>
          <ArrowLeft size={16} />
          Back to events
        </button>

        <div className={styles.detailBanner} />

        {error ? <p className={styles.error}>{error}</p> : null}

        <div className={styles.detailGrid}>
          <section className={styles.panel}>
            <div className={styles.badges}>
              <span className={`${styles.badge} ${isTraining ? styles.badgeTraining : styles.badgeTournament}`}>
                {type}
              </span>
              <span className={`${styles.badge} ${isCancelled ? styles.badgeCancelled : styles.badgeUpcoming}`}>
                {status}
              </span>
            </div>
            <h1 className={styles.detailTitle}>{event.title}</h1>
            <p className={styles.subtitle}>Organized by {event.organizerName}</p>

            <h2 className={styles.sectionTitle}>About this event</h2>
            <p className={styles.description}>{event.description}</p>

            <div className={styles.metaGrid}>
              <div className={styles.metaItem}>
                <CalendarDays className={styles.metaIcon} />
                <div>
                  <strong>Date & Time</strong>
                  <span className={styles.smallMeta}>{formatEventDate(event.startDatetime)}</span>
                  <span className={styles.smallMeta}>
                    {formatEventTime(event.startDatetime)} - {formatEventTime(event.endDatetime)}
                  </span>
                </div>
              </div>
              <div className={styles.metaItem}>
                <MapPin className={styles.metaIcon} />
                <div>
                  <strong>Location</strong>
                  <span className={styles.smallMeta}>{event.location}</span>
                  {event.courtName ? <span className={styles.smallMeta}>{event.courtName}</span> : null}
                </div>
              </div>
              <div className={styles.metaItem}>
                <Users className={styles.metaIcon} />
                <div>
                  <strong>Capacity</strong>
                  <span className={styles.smallMeta}>
                    {event.registeredCount} / {event.capacity} registered
                  </span>
                  <span className={styles.successText}>{event.spotsLeft} spots left</span>
                </div>
              </div>
              <div className={styles.metaItem}>
                <Clock className={styles.metaIcon} />
                <div>
                  <strong>Registration Deadline</strong>
                  <span className={styles.smallMeta}>{formatEventDate(event.registrationDeadline)}</span>
                  <span className={styles.smallMeta}>{formatEventTime(event.registrationDeadline)}</span>
                </div>
              </div>
              <div className={styles.metaItem}>
                <Trophy className={styles.metaIcon} />
                <div>
                  <strong>Organizer Type</strong>
                  <span className={styles.smallMeta}>{event.organizerType || "COURT"}</span>
                </div>
              </div>
            </div>

            <div className={styles.divider} />
            <h2 className={styles.sectionTitle}>Rules & Notes</h2>
            <p className={styles.description}>{event.rulesNotes || "No additional rules or notes."}</p>
          </section>

          <aside className={styles.sidebar}>
            <div className={styles.sidebarStack}>
              {event.canManage ? (
                <>
                  <Link className={styles.primaryButton} to={`/events/${event.id}/participants`}>
                    Manage Participants
                  </Link>
                  <Link className={styles.secondaryButton} to={`/events/${event.id}/edit`}>
                    <Edit3 size={16} />
                    Edit Event
                  </Link>
                  <button className={styles.dangerButton} type="button" onClick={handleCancelEvent} disabled={busy || !event.canCancel}>
                    Cancel Event
                  </button>
                </>
              ) : event.isRegistered ? (
                <button className={styles.secondaryButton} type="button" onClick={handleCancelRegistration} disabled={busy}>
                  Cancel Registration
                </button>
              ) : (
                <button className={styles.primaryButton} type="button" onClick={handleJoin} disabled={busy || !event.canJoin}>
                  Join Event
                </button>
              )}
            </div>
            <div className={styles.statusList}>
              <div className={styles.statusRow}><span>Status</span><strong>{status}</strong></div>
              <div className={styles.statusRow}><span>Type</span><strong>{type}</strong></div>
              <div className={styles.statusRow}><span>Visibility</span><strong>{String(event.visibility || "public").toLowerCase()}</strong></div>
            </div>
            <div style={{ marginTop: 18 }}>
              <EventNotificationSubscribe eventId={event.id} />
            </div>
          </aside>
        </div>

        <section className={styles.panel} style={{ marginTop: 26 }}>
          <div className={styles.titleRow}>
            <h2 className={styles.sectionTitle}>Participants ({event.registeredCount})</h2>
            {event.canManage ? (
              <Link className={styles.inlinePrimaryLink} to={`/events/${event.id}/participants`}>
                Manage Participants
              </Link>
            ) : null}
          </div>
          <div className={styles.participantList}>
            {participants.length === 0 ? (
              <div className={styles.emptyState} style={{ minHeight: 120 }}>
                <Trophy className={styles.emptyIcon} />
                <div>No participants yet</div>
              </div>
            ) : (
              participants.map((participant) => (
                <div className={styles.participantRow} key={participant.registrationId}>
                  <span className={styles.avatar}>{participant.initials}</span>
                  <div className={styles.participantBody}>
                    <strong>{participant.name}</strong>
                    <span className={styles.smallMeta}>Registered {formatEventDate(participant.registeredAt)}</span>
                  </div>
                </div>
              ))
            )}
          </div>
        </section>
      </main>
      <CourtFooter />
    </div>
  );
}
