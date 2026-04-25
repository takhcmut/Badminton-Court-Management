import { useEffect, useMemo, useState } from "react";
import { CalendarDays, Filter, Plus, Search } from "lucide-react";
import { Link } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getEvents } from "../api/eventApi";
import { EventCard } from "./EventCard";
import styles from "./EventPages.module.css";

const TABS = [
  { key: "discover", label: "Discover Events" },
  { key: "my", label: "My Registrations" },
  { key: "managed", label: "Managed Events" },
];

function canCreate(roles) {
  const normalized = Array.isArray(roles) ? roles.map((role) => String(role).toUpperCase()) : [];
  return normalized.includes("ADMIN") || normalized.includes("STAFF") || normalized.includes("OWNER");
}

export function EventsListPage() {
  const { roles } = useAuthSession();
  const [tab, setTab] = useState("discover");
  const [keyword, setKeyword] = useState("");
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const showCreate = canCreate(roles);

  useEffect(() => {
    let ignore = false;
    getEvents(tab, keyword).then((res) => {
      if (ignore) return;
      setEvents(res.data || []);
      setError(res.success ? "" : res.message || "Could not load events");
      setLoading(false);
    });
    return () => {
      ignore = true;
    };
  }, [tab, keyword]);

  const emptyCopy = useMemo(() => {
    if (tab === "my") return "You haven't registered for any events yet.";
    if (tab === "managed") return "You don't manage any events yet.";
    return "No public events match your search.";
  }, [tab]);

  return (
    <div className={styles.page}>
      <CourtHeader navSection="events" />
      <main className={styles.main}>
        <div className={styles.titleRow}>
          <div>
            <h1 className={styles.pageTitle}>Events</h1>
            <p className={styles.subtitle}>Discover tournaments, training sessions, and social gatherings</p>
          </div>
          {showCreate ? (
            <Link className={styles.primaryButton} to="/events/create">
              <Plus size={17} />
              Create Event
            </Link>
          ) : null}
        </div>

        <div className={styles.tabs}>
          {TABS.map((item) => (
            <button
              key={item.key}
              type="button"
              className={`${styles.tab} ${tab === item.key ? styles.tabActive : ""}`}
              onClick={() => setTab(item.key)}
            >
              {item.label}
            </button>
          ))}
        </div>

        <div className={styles.listToolbar}>
          <div className={styles.searchWrap} style={{ flex: "1 1 auto", position: "relative" }}>
            <Search size={17} style={{ position: "absolute", left: 14, top: 14, color: "#94a3b8" }} />
            <input
              className={styles.search}
              style={{ paddingLeft: 42 }}
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              placeholder="Search events..."
            />
          </div>
          <button className={styles.secondaryButton} type="button">
            <Filter size={17} />
            Filters
          </button>
        </div>

        {error ? <p className={styles.error}>{error}</p> : null}

        {!loading && events.length === 0 ? (
          <div className={styles.emptyState}>
            <CalendarDays className={styles.emptyIcon} />
            <div className={styles.emptyTitle}>No events found</div>
            <div>{emptyCopy}</div>
          </div>
        ) : (
          <div className={styles.cardsGrid}>
            {events.map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </main>
      <CourtFooter />
    </div>
  );
}
