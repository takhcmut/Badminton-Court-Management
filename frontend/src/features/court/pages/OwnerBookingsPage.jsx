import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import styles from "./OwnerBookingsPage.module.css";

import { CourtHeader } from "../components/CourtHeader";
import { CourtFooter } from "../components/CourtFooter";
import { IconArrowLeft } from "../components/icons/IconArrowLeft";
import {
  getCourtBookingItems,
  updateBookingItemStatus,
} from "../../booking/api/bookingApi";
import { getCurrentUserId } from "../../auth/utils/authStorage";

function formatPriceVnd(value) {
  const n = Number(value || 0);
  return `${n.toLocaleString("vi-VN")} VND`;
}

function formatRevenueCompact(value) {
  const n = Number(value || 0);
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(1)}K`;
  return `${n}`;
}

function formatDateText(iso) {
  if (!iso) return "-";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "-";

  return d.toLocaleDateString("en-US", {
    month: "short",
    day: "2-digit",
    year: "numeric",
  });
}

function formatTimeSlot(startIso, endIso) {
  if (!startIso || !endIso) return "-";

  const start = new Date(startIso);
  const end = new Date(endIso);

  const fmt = (d) =>
    d.toLocaleTimeString("en-GB", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
    });

  return `${fmt(start)} - ${fmt(end)}`;
}

function getCustomerName(row) {
  if (row?.isGuest) return row?.guestName || "Guest";
  return row?.customerName || "Unknown customer";
}

function getItemStatusMeta(statusRaw) {
  const s = String(statusRaw || "").trim().toUpperCase();

  switch (s) {
    case "PENDING":
      return { label: "Pending", cls: styles.statusPending };
    case "CONFIRMED":
      return { label: "Confirmed", cls: styles.statusConfirmed };
    case "IN_PLAY":
      return { label: "In Play", cls: styles.statusInPlay };
    case "COMPLETED":
      return { label: "Completed", cls: styles.statusCompleted };
    case "REJECTED":
      return { label: "Rejected", cls: styles.statusRejected };
    case "CANCELLED":
      return { label: "Cancelled", cls: styles.statusCancelled };
    default:
      return { label: s || "-", cls: styles.statusDefault };
  }
}

function getRowActions(statusRaw) {
  const s = String(statusRaw || "").trim().toUpperCase();

  switch (s) {
    case "PENDING":
      return [
        { key: "approve", label: "Approve", tone: "primary" },
        { key: "reject", label: "Reject", tone: "danger" },
        { key: "cancel", label: "Cancel", tone: "ghost" },
      ];

    case "CONFIRMED":
      return [
        { key: "start", label: "Start", tone: "primary" },
        { key: "cancel", label: "Cancel", tone: "ghost" },
      ];

    case "IN_PLAY":
      return [{ key: "complete", label: "Complete", tone: "primary" }];

    case "COMPLETED":
    case "REJECTED":
    case "CANCELLED":
    default:
      return [{ key: "view", label: "View", tone: "ghost" }];
  }
}

function toActionPayload(actionKey, actorUserId) {
  if (!actorUserId) return null;

  switch (actionKey) {
    case "approve":
      return { action: "APPROVE", actorUserId };
    case "reject":
      return { action: "REJECT", actorUserId };
    case "cancel":
      return { action: "CANCEL", actorUserId };
    case "start":
      return { action: "START", actorUserId };
    case "complete":
      return { action: "COMPLETE", actorUserId };
    default:
      return null;
  }
}

export function OwnerBookingsPage() {
  const navigate = useNavigate();
  const { courtId } = useParams();

  const [bookingItems, setBookingItems] = useState([]);
  const [courtName, setCourtName] = useState("Court");
  const [loading, setLoading] = useState(true);
  const [actionLoadingId, setActionLoadingId] = useState(null);

  const isFetchingRef = useRef(false);
  const mountedRef = useRef(true);

  const loadData = useCallback(async () => {
    if (!courtId || isFetchingRef.current) return;

    isFetchingRef.current = true;
    setLoading(true);

    try {
      const res = await getCourtBookingItems({ courtId });
      const payload = res?.data ?? res ?? {};

      if (!mountedRef.current) return;

      setBookingItems(Array.isArray(payload?.items) ? payload.items : []);
      setCourtName(payload?.courtName || "Court");
    } catch (error) {
      if (!mountedRef.current) return;

      setBookingItems([]);
      setCourtName("Court");
    } finally {
      if (mountedRef.current) {
        setLoading(false);
      }
      isFetchingRef.current = false;
    }
  }, [courtId]);

  useEffect(() => {
    mountedRef.current = true;
    loadData();

    return () => {
      mountedRef.current = false;
    };
  }, [loadData]);

  const stats = useMemo(() => {
    const totalBookings = bookingItems.length;
    const confirmed = bookingItems.filter((x) => x.status === "CONFIRMED").length;
    const completed = bookingItems.filter((x) => x.status === "COMPLETED").length;

    const revenue = bookingItems
      .filter((x) => x.status === "COMPLETED")
      .reduce((sum, x) => sum + Number(x.price || 0), 0);

    return {
      totalBookings,
      confirmed,
      completed,
      revenue,
    };
  }, [bookingItems]);

  const onBack = () => navigate(-1);

  const onAction = async (actionKey, row) => {
    if (actionKey === "view") {
      alert(`Booking Item: ${row.itemId}\nOrder: ${row.bookingOrderId}`);
      return;
    }

    if (loading || actionLoadingId) return;

    const actorUserId = getCurrentUserId();
    if (!actorUserId) {
      alert("Không tìm thấy người dùng hiện tại. Vui lòng đăng nhập lại.");
      return;
    }

    const payload = toActionPayload(actionKey, actorUserId);
    if (!payload) return;

    try {
      setActionLoadingId(row.itemId);

      const res = await updateBookingItemStatus(row.itemId, payload);

      if (!res?.success) {
        throw new Error(res?.message || "Update booking item status failed");
      }

      await loadData();
    } catch (error) {
      console.error("Failed to update booking item status", error);
      alert(error?.message || "Update booking item status failed");
    } finally {
      setActionLoadingId(null);
    }
  };

  return (
    <div className={styles.wrap}>
      <CourtHeader value="OWNER" />

      <main className={styles.page}>
        <button
          type="button"
          className={styles.backLink}
          onClick={onBack}
          disabled={loading || !!actionLoadingId}
        >
          <IconArrowLeft className={styles.backIcon} />
          <span>Back to Courts</span>
        </button>

        <div className={styles.heading}>
          <h1>Bookings - {courtName}</h1>
          <p>View all booking items for this court</p>
        </div>

        <section className={styles.statsGrid}>
          <article className={styles.statCard}>
            <div className={styles.statLabel}>Total Booking Items</div>
            <div className={styles.statValue}>{stats.totalBookings}</div>
          </article>

          <article className={styles.statCard}>
            <div className={styles.statLabel}>Confirmed</div>
            <div className={`${styles.statValue} ${styles.green}`}>{stats.confirmed}</div>
          </article>

          <article className={styles.statCard}>
            <div className={styles.statLabel}>Completed</div>
            <div className={`${styles.statValue} ${styles.blue}`}>{stats.completed}</div>
          </article>

          <article className={styles.statCard}>
            <div className={styles.statLabel}>Revenue</div>
            <div className={`${styles.statValue} ${styles.green}`}>
              {formatRevenueCompact(stats.revenue)}
            </div>
          </article>
        </section>

        <section className={styles.tableCard}>
          <div className={styles.tableWrap}>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>BOOKING ITEM ID</th>
                  <th>CUSTOMER</th>
                  <th>DATE</th>
                  <th>TIME SLOT</th>
                  <th>PRICE</th>
                  <th>STATUS</th>
                  <th className={styles.actionsHead}>ACTIONS</th>
                </tr>
              </thead>

              <tbody>
                {loading ? (
                  <tr>
                    <td colSpan={7}>Loading...</td>
                  </tr>
                ) : bookingItems.length === 0 ? (
                  <tr>
                    <td colSpan={7}>No booking items found</td>
                  </tr>
                ) : (
                  bookingItems.map((row) => {
                    const status = getItemStatusMeta(row.status);
                    const actions = getRowActions(row.status);
                    const isSubmitting = actionLoadingId === row.itemId;
                    const disableRow = loading || !!actionLoadingId;

                    return (
                      <tr key={row.itemId}>
                        <td className={styles.bookingId}>
                          {String(row.itemId).slice(0, 8).toUpperCase()}
                        </td>
                        <td>{getCustomerName(row)}</td>
                        <td>{formatDateText(row.startTime)}</td>
                        <td>{formatTimeSlot(row.startTime, row.endTime)}</td>
                        <td>{formatPriceVnd(row.price)}</td>
                        <td>
                          <span className={`${styles.statusBadge} ${status.cls}`}>
                            {status.label}
                          </span>
                        </td>
                        <td>
                          <div className={styles.actions}>
                            {actions.map((action) => (
                              <button
                                key={action.key}
                                type="button"
                                disabled={disableRow}
                                className={`${styles.actionBtn} ${styles[action.tone]}`}
                                onClick={() => onAction(action.key, row)}
                              >
                                {isSubmitting ? "Processing..." : action.label}
                              </button>
                            ))}
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </section>
      </main>

      <CourtFooter />
    </div>
  );
}