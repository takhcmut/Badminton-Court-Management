import { useEffect, useMemo, useState } from "react";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { TodayBookingsStats } from "../components/TodayBookingStats";
import { TodayBookingCard } from "../components/TodayBookingCard";
import {
  getCourtBookingItems,
  updateBookingItemStatus,
} from "../api/staffApi";
import styles from "./TodayBookingsPage.module.css";

export function TodayBookingsPage() {
  const [bookingDate, setBookingDate] = useState("Tuesday, February 10, 2026");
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
          courtId: "mock-court-id",
          status: "",
          from: "",
          to: "",
        });

        if (cancelled) return;

        if (res?.success) {
          setBookingDate(res?.data?.bookingDate || "Tuesday, February 10, 2026");
          setStats(
            res?.data?.stats || {
              total: 0,
              pending: 0,
              active: 0,
              completed: 0,
            }
          );
          setItems(Array.isArray(res?.data?.items) ? res.data.items : []);
        } else {
          setError(res?.message || "Failed to load bookings");
        }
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

  async function handleUpdateStatus(bookingItemId, newStatus) {
    try {
      setProcessingId(bookingItemId);
      setError("");

      const res = await updateBookingItemStatus(bookingItemId, {
        status: newStatus,
      });

      if (res?.success) {
        setItems((prev) =>
          prev.map((item) => {
            if (item.bookingItemId !== bookingItemId) return item;

            const next = { ...item, status: newStatus };

            if (newStatus === "CHECKED_IN" && !next.checkInTime) {
              next.checkInTime = "10:00";
            }

            if (newStatus === "IN_PROGRESS") {
              next.note = "";
            }

            if (newStatus === "COMPLETED") {
              next.note = "Session completed";
            }

            return next;
          })
        );
      } else {
        setError(res?.message || "Failed to update booking status");
      }
    } catch (err) {
      setError(err?.message || "Failed to update booking status");
    } finally {
      setProcessingId("");
    }
  }

  const derivedStats = useMemo(() => {
    return {
      total: items.length,
      pending: items.filter((x) => x.status === "PENDING").length,
      active: items.filter((x) =>
        ["IN_PROGRESS", "CHECKED_IN"].includes(x.status)
      ).length,
      completed: items.filter((x) => x.status === "COMPLETED").length,
    };
  }, [items]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <section className={styles.hero}>
          <h1 className={styles.pageTitle}>Today's Bookings</h1>
          <p className={styles.pageDate}>{bookingDate}</p>
        </section>

        <TodayBookingsStats stats={items.length ? derivedStats : stats} />

        {loadingPage ? (
          <div className={styles.stateBox}>Loading bookings...</div>
        ) : null}

        {error ? <div className={styles.stateBox}>{error}</div> : null}

        {!loadingPage && !error ? (
          <section className={styles.listSection}>
            {items.map((booking) => (
              <TodayBookingCard
                key={booking.bookingItemId}
                booking={booking}
                loading={processingId === booking.bookingItemId}
                onAction={(nextStatus) =>
                  handleUpdateStatus(booking.bookingItemId, nextStatus)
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