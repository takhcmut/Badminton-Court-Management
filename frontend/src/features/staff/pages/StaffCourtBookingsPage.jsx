import { useEffect, useMemo, useState } from "react";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { BookingsStats } from "../components/BookingStats";
import { BookingCard } from "../components/BookingCard";
import {
  getCourtBookingItems,
  updateBookingItemStatus,
} from "../../booking/api/bookingApi";
import styles from "./StaffCourtBookingsPage.module.css";

const COURT_ID = "51ff01f0-881e-477f-9d9f-2455f2a5a0f1";
const ACTOR_USER_ID = "aaaaaaaa-0000-0000-0000-000000000001";

function normalizeDisplayDate(value) {
  if (!value) return "";
  return String(value).trim();
}

function getEarliestBookingDate(items = []) {
  const firstStartTime = [...items]
    .map((item) => item?.startTime)
    .filter(Boolean)
    .sort()[0];

  return firstStartTime ? normalizeDisplayDate(firstStartTime) : "";
}

function deriveStats(items = []) {
  return {
    total: items.length,
    pending: items.filter((x) => x.status === "PENDING").length,
    active: items.filter((x) =>
      ["CONFIRMED", "CHECKED_IN", "IN_PLAY", "IN_PROGRESS"].includes(x.status)
    ).length,
    completed: items.filter((x) => x.status === "COMPLETED").length,
  };
}

export function StaffCourtBookingsPage() {
  const [displayDate, setDisplayDate] = useState("");
  const [courtName, setCourtName] = useState("");
  const [stats, setStats] = useState({
    total: 0,
    pending: 0,
    active: 0,
    completed: 0,
  });
  const [items, setItems] = useState([]);
  const [loadingPage, setLoadingPage] = useState(true);
  const [error, setError] = useState("");
  const [processingId, setProcessingId] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function fetchBookings() {
      try {
        setLoadingPage(true);
        setError("");

        const res = await getCourtBookingItems({
          courtId: COURT_ID,
          status: "",
          from: "",
          to: "",
        });

        if (cancelled) return;

        if (!res?.success) {
          setError(res?.message || "Failed to load bookings");
          return;
        }

        const details = res?.data || {};
        const bookingItems = Array.isArray(details?.items) ? details.items : [];

        const normalizedItems = bookingItems.map((item) => ({
          ...item,
          bookingItemId: item?.bookingItemId ?? item?.itemId ?? item?.id,
        }));

        setItems(normalizedItems);
        setCourtName(details?.courtName || normalizedItems?.[0]?.courtName || "");
        setDisplayDate(
          normalizeDisplayDate(details?.bookingDate) ||
            getEarliestBookingDate(normalizedItems)
        );
        setStats(details?.stats || deriveStats(normalizedItems));
      } catch (err) {
        if (!cancelled) {
          setError(err?.message || "Failed to load bookings");
        }
      } finally {
        if (!cancelled) {
          setLoadingPage(false);
        }
      }
    }

    fetchBookings();

    return () => {
      cancelled = true;
    };
  }, []);

  async function handleAction(bookingItemId, action) {
    try {
      setProcessingId(bookingItemId);
      setError("");

      const res = await updateBookingItemStatus(bookingItemId, {
        action,
        actorUserId: ACTOR_USER_ID,
      });

      if (!res?.success) {
        setError(res?.message || "Failed to update booking status");
        return;
      }

      setItems((prev) =>
        prev.map((item) => {
          if (item.bookingItemId !== bookingItemId) return item;

          const next = { ...item };

          if (action === "APPROVE") {
            next.status = "CONFIRMED";
            next.approvedAt = new Date().toISOString();
            next.approvedBy = ACTOR_USER_ID;
            next.checkInTime = new Date().toISOString();
          }

          if (action === "REJECT") {
            next.status = "REJECTED";
            next.cancelledAt = new Date().toISOString();
          }

          if (action === "CANCEL") {
            next.status = "CANCELLED";
            next.cancelledAt = new Date().toISOString();
          }

          if (action === "START") {
            next.status = "IN_PLAY";
          }

          if (action === "COMPLETE") {
            next.status = "COMPLETED";
          }

          return next;
        })
      );
    } catch (err) {
      setError(err?.message || "Failed to update booking status");
    } finally {
      setProcessingId("");
    }
  }

  const derivedStatsMemo = useMemo(() => deriveStats(items), [items]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <section className={styles.hero}>
          <h1 className={styles.pageTitle}>Staff Bookings</h1>
          <p className={styles.pageDate}>
            {courtName || "Unknown court"}
            {displayDate ? ` • ${displayDate}` : ""}
          </p>
        </section>

        <BookingsStats stats={items.length ? derivedStatsMemo : stats} />

        {loadingPage ? (
          <div className={styles.stateBox}>Loading bookings...</div>
        ) : null}

        {error ? <div className={styles.stateBox}>{error}</div> : null}

        {!loadingPage && !error ? (
          <section className={styles.listSection}>
            {items.map((booking) => (
              <BookingCard
                key={booking.bookingItemId}
                booking={booking}
                loading={processingId === booking.bookingItemId}
                onAction={(action) =>
                  handleAction(booking.bookingItemId, action)
                }
              />
            ))}
          </section>
        ) : null}
      </Container>

      <CourtFooter />
    </div>
  );
}