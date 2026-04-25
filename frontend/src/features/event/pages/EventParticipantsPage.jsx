import { useEffect, useState } from "react";
import { ArrowLeft, Clock, Mail, X } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getEventDetail, removeParticipant } from "../api/eventApi";
import styles from "./EventPages.module.css";
import { formatDateTime } from "./eventViewUtils";

export function EventParticipantsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [event, setEvent] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let ignore = false;
    getEventDetail(id).then((res) => {
      if (ignore) return;
      setEvent(res.data);
      setError(res.success ? "" : res.message || "Could not load participants");
    });
    return () => {
      ignore = true;
    };
  }, [id]);

  const remove = async (registrationId) => {
    if (!window.confirm("Remove this participant?")) return;
    const res = await removeParticipant(id, registrationId);
    if (res.success) setEvent(res.data);
    else setError(res.message || "Could not remove participant");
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

  if (!event.canManage) {
    return (
      <div className={styles.page}>
        <CourtHeader navSection="events" />
        <main className={styles.main}>
          <button className={styles.backLink} type="button" onClick={() => navigate(`/events/${id}`)}>
            <ArrowLeft size={16} />
            Back to event
          </button>
          <p className={styles.error}>You do not have permission to manage this event.</p>
        </main>
        <CourtFooter />
      </div>
    );
  }

  const participants = Array.isArray(event.participants) ? event.participants : [];
  const mailto = participants.length
    ? `mailto:${participants.map((p) => p.email).filter(Boolean).join(",")}?subject=${encodeURIComponent(event.title)}`
    : "mailto:";

  return (
    <div className={styles.page}>
      <CourtHeader navSection="events" />
      <main className={styles.main}>
        <button className={styles.backLink} type="button" onClick={() => navigate(`/events/${id}`)}>
          <ArrowLeft size={16} />
          Back to event
        </button>
        <h1 className={styles.pageTitle}>Manage Participants</h1>
        <p className={styles.subtitle}>{event.title}</p>
        {error ? <p className={styles.error}>{error}</p> : null}

        <div className={styles.summaryGrid}>
          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Total Capacity</div>
            <div className={styles.summaryValue}>{event.capacity}</div>
          </div>
          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Registered</div>
            <div className={styles.summaryValue} style={{ color: "#16a34a" }}>{event.registeredCount}</div>
          </div>
          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Spots Left</div>
            <div className={styles.summaryValue} style={{ color: "#2563eb" }}>{event.spotsLeft}</div>
          </div>
          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Cancelled</div>
            <div className={styles.summaryValue} style={{ color: "#dc2626" }}>{event.cancelledCount}</div>
          </div>
        </div>

        <div className={styles.actionsRow}>
          <Link className={styles.primaryButton} to={`/events/${id}/edit`}>Edit Event</Link>
          <a className={styles.secondaryButton} href={mailto}>
            <Mail size={16} />
            Email All Participants
          </a>
        </div>

        <section className={styles.panel} style={{ marginTop: 28, padding: 0 }}>
          <div style={{ padding: "22px 26px", borderBottom: "1px solid #e2e8f0" }}>
            <h2 className={styles.sectionTitle}>Registered Participants ({participants.length})</h2>
          </div>
          <div className={styles.participantList} style={{ padding: 24 }}>
            {participants.map((participant) => (
              <div className={styles.participantRow} key={participant.registrationId}>
                <span className={styles.avatar}>{participant.initials}</span>
                <div className={styles.participantBody}>
                  <strong>{participant.name}</strong>
                  <span className={`${styles.smallMeta} ${styles.participantMetaLine}`}>
                    <span className={styles.participantMetaItem}>
                      <Mail size={13} /> {participant.email || "No email"}
                    </span>
                    <span className={styles.participantMetaItem}>
                      <Clock size={13} /> Registered {formatDateTime(participant.registeredAt)}
                    </span>
                  </span>
                </div>
                <button className={styles.removeButton} type="button" onClick={() => remove(participant.registrationId)} title="Remove participant">
                  <X size={18} />
                </button>
              </div>
            ))}
          </div>
        </section>
      </main>
      <CourtFooter />
    </div>
  );
}
