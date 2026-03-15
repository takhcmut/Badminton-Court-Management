import { useMemo } from "react";
import { useNavigate } from "react-router-dom";
import styles from "./OwnerBookingsPage.module.css";

import { CourtHeader } from "../components/CourtHeader";
import { CourtFooter } from "../components/CourtFooter";
import { IconArrowLeft } from "../components/icons/IconArrowLeft";
import { IconEdit } from "../components/icons/IconEdit";
import { IconTrash } from "../components/icons/IconTrash";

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
      return [{ key: "view", label: "View", tone: "ghost" }];

    default:
      return [{ key: "view", label: "View", tone: "ghost" }];
  }
}

export function OwnerBookingsPage() {
  const navigate = useNavigate();

  /**
   * Mock data theo đúng structure thực tế hơn:
   * - row hiển thị theo booking_item
   * - có thêm info từ booking_order
   */
  const bookingItems = useMemo(
    () => [
      {
        itemId: "4f21d9ef-a2ac-4f42-8e7d-9a1011c11111",
        bookingOrderId: "9b71dc11-f220-4fcb-b9a7-10a201010001",
        courtId: "court-1",
        courtName: "Star Badminton Center",

        customerName: "Nguyen Van A",
        isGuest: false,
        guestName: null,
        guestPhone: null,

        startTime: "2026-02-15T18:00:00+07:00",
        endTime: "2026-02-15T19:00:00+07:00",
        price: 180000,
        status: "PENDING",

        approvedBy: null,
        approvedAt: null,
        cancelledAt: null,
        cancellationReason: null,
      },
      {
        itemId: "8d2ad7bc-9242-49fb-86fe-9f2200aa2222",
        bookingOrderId: "9b71dc11-f220-4fcb-b9a7-10a201010002",
        courtId: "court-1",
        courtName: "Star Badminton Center",

        customerName: null,
        isGuest: true,
        guestName: "Pham Thi D",
        guestPhone: "0901234567",

        startTime: "2026-02-16T14:00:00+07:00",
        endTime: "2026-02-16T15:00:00+07:00",
        price: 150000,
        status: "CONFIRMED",

        approvedBy: "staff-1",
        approvedAt: "2026-02-15T12:00:00+07:00",
        cancelledAt: null,
        cancellationReason: null,
      },
      {
        itemId: "0b61ef2d-5b79-4ab0-8ef9-1ee3300b3333",
        bookingOrderId: "9b71dc11-f220-4fcb-b9a7-10a201010003",
        courtId: "court-1",
        courtName: "Star Badminton Center",

        customerName: "Tran Minh K",
        isGuest: false,
        guestName: null,
        guestPhone: null,

        startTime: "2026-02-16T16:00:00+07:00",
        endTime: "2026-02-16T17:00:00+07:00",
        price: 200000,
        status: "IN_PLAY",

        approvedBy: "staff-2",
        approvedAt: "2026-02-16T15:00:00+07:00",
        cancelledAt: null,
        cancellationReason: null,
      },
      {
        itemId: "4ce4958d-1daa-4f8b-9f81-fff4400b4444",
        bookingOrderId: "9b71dc11-f220-4fcb-b9a7-10a201010004",
        courtId: "court-1",
        courtName: "Star Badminton Center",

        customerName: "Le Thi H",
        isGuest: false,
        guestName: null,
        guestPhone: null,

        startTime: "2026-02-17T08:00:00+07:00",
        endTime: "2026-02-17T09:00:00+07:00",
        price: 120000,
        status: "COMPLETED",

        approvedBy: "staff-2",
        approvedAt: "2026-02-16T18:00:00+07:00",
        cancelledAt: null,
        cancellationReason: null,
      },
    ],
    []
  );

  const courtName = bookingItems[0]?.courtName || "Star Badminton Center";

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

  const onAction = (actionKey, row) => {
    switch (actionKey) {
      case "approve":
        alert(`TODO API: update booking_item ${row.itemId} -> CONFIRMED`);
        break;
      case "reject":
        alert(`TODO API: update booking_item ${row.itemId} -> REJECTED`);
        break;
      case "cancel":
        alert(`TODO API: update booking_item ${row.itemId} -> CANCELLED`);
        break;
      case "start":
        alert(`TODO API: update booking_item ${row.itemId} -> IN_PLAY`);
        break;
      case "complete":
        alert(`TODO API: update booking_item ${row.itemId} -> COMPLETED`);
        break;
      default:
        alert(`Booking Item: ${row.itemId}\nOrder: ${row.bookingOrderId}`);
        break;
    }
  };

  return (
    <div className={styles.wrap}>
      <CourtHeader value="OWNER" />

      <main className={styles.page}>
        <button type="button" className={styles.backLink} onClick={onBack}>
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
                {bookingItems.map((row) => {
                  const status = getItemStatusMeta(row.status);
                  const actions = getRowActions(row.status);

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
                              className={`${styles.actionBtn} ${styles[action.tone]}`}
                              onClick={() => onAction(action.key, row)}
                            >
                              {action.label}
                            </button>
                          ))}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </section>
      </main>

      <CourtFooter />
    </div>
  );
}