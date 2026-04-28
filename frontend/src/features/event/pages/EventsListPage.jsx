import { useEffect, useMemo, useState } from "react";
import { CalendarDays, Filter, Plus, Search } from "lucide-react";
import { Link } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getEvents } from "../api/eventApi";
import { getMyClubs } from "../../club/api/clubApi";
import { EventCard } from "./EventCard";
import styles from "./EventPages.module.css";

const TABS = [
  { key: "discover", label: "Discover Events" },
  { key: "my", label: "My Registrations" },
  { key: "managed", label: "Managed Events" },
];

export function EventsListPage() {
  const { loggedIn, roles } = useAuthSession();
  const [tab, setTab] = useState("discover");
  const [keyword, setKeyword] = useState("");
  const [showFilters, setShowFilters] = useState(false);
  const [filters, setFilters] = useState({ eventType: "", status: "" });
  const [events, setEvents] = useState([]);
  const [canCreateEvent, setCanCreateEvent] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const normalizedRoles = Array.isArray(roles) ? roles.map((role) => String(role).toUpperCase()) : [];
  const isSystemAdmin = normalizedRoles.includes("ADMIN");
  const isStaff = normalizedRoles.includes("STAFF") && !isSystemAdmin;
  const showCreate = loggedIn && !isStaff && canCreateEvent;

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

  useEffect(() => {
    let ignore = false;

    const loadCreatePermission = async () => {
      if (!loggedIn || isStaff) {
        setCanCreateEvent(false);
        return;
      }
      if (isSystemAdmin) {
        setCanCreateEvent(true);
        return;
      }

      const res = await getMyClubs();
      if (ignore) return;
      setCanCreateEvent(Boolean(res.success && (res.data?.managedClubs || []).length > 0));
    };

    loadCreatePermission();
    window.addEventListener("focus", loadCreatePermission);

    return () => {
      ignore = true;
      window.removeEventListener("focus", loadCreatePermission);
    };
  }, [loggedIn, isStaff, isSystemAdmin]);

  const visibleEvents = useMemo(() => {
    return events.filter((event) => {
      if (filters.eventType && String(event.eventType || "").toUpperCase() !== filters.eventType) {
        return false;
      }

      if (filters.status && String(event.status || "").toUpperCase() !== filters.status) {
        return false;
      }

      return true;
    });
  }, [events, filters.eventType, filters.status]);

  const emptyCopy = useMemo(() => {
    if (tab === "my") return "You haven't registered for any events yet.";
    if (tab === "managed") return "You don't manage any events yet.";
    return "No public events match your search.";
  }, [tab]);

  const updateFilter = (field, value) => {
    setFilters((current) => ({ ...current, [field]: value }));
  };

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
          <div className={styles.searchWrap}>
            <Search className={styles.searchIcon} size={17} />
            <input
              className={styles.search}
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              placeholder="Search events..."
            />
          </div>
          <button
            className={styles.secondaryButton}
            type="button"
            onClick={() => setShowFilters((value) => !value)}
            aria-expanded={showFilters}
          >
            <Filter size={17} />
            Filters
          </button>
        </div>

        {showFilters ? (
          <div className={styles.filterPanel}>
            <div className={styles.filterGrid}>
              <label className={styles.field}>
                <span className={styles.label}>Event Type</span>
                <select
                  className={styles.select}
                  value={filters.eventType}
                  onChange={(event) => updateFilter("eventType", event.target.value)}
                >
                  <option value="">All event types</option>
                  <option value="TOURNAMENT">Tournament</option>
                  <option value="TRAINING">Training</option>
                  <option value="SOCIAL">Social</option>
                </select>
              </label>

              <label className={styles.field}>
                <span className={styles.label}>Status</span>
                <select
                  className={styles.select}
                  value={filters.status}
                  onChange={(event) => updateFilter("status", event.target.value)}
                >
                  <option value="">All statuses</option>
                  <option value="OPEN_REGISTRATION">Upcoming</option>
                  <option value="LOCKED">Locked</option>
                  <option value="IN_PROGRESS">In progress</option>
                  <option value="COMPLETED">Completed</option>
                  <option value="CANCELLED">Cancelled</option>
                </select>
              </label>
            </div>

            <div className={styles.filterActions}>
              <button
                className={styles.secondaryButton}
                type="button"
                onClick={() => setFilters({ eventType: "", status: "" })}
              >
                Clear
              </button>
            </div>
          </div>
        ) : null}

        {error ? <p className={styles.error}>{error}</p> : null}

        {!loading && visibleEvents.length === 0 ? (
          <div className={styles.emptyState}>
            <CalendarDays className={styles.emptyIcon} />
            <div className={styles.emptyTitle}>No events found</div>
            <div>{emptyCopy}</div>
          </div>
        ) : (
          <div className={styles.cardsGrid}>
            {visibleEvents.map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </main>
      <CourtFooter />
    </div>
  );
}
