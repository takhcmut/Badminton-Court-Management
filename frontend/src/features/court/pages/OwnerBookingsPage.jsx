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
import {
  assignCourtStaff,
  deactivateCourtStaff,
  getAssignableStaffUsers,
  getCourtStaffAssignments,
} from "../../staff/api/staffApi";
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

function formatDateTimeText(iso) {
  if (!iso) return "-";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "-";

  return d.toLocaleString("en-GB", {
    hour12: false,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatTimeSlot(startIso, endIso) {
  if (!startIso || !endIso) return "-";

  const start = new Date(startIso);
  const end = new Date(endIso);

  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) return "-";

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

function addMinutes(date, minutes) {
  return new Date(date.getTime() + minutes * 60 * 1000);
}

function isValidDate(value) {
  return value instanceof Date && !Number.isNaN(value.getTime());
}

function getRowActions(row) {
  const s = String(row?.status || "").trim().toUpperCase();
  const now = new Date();

  const start = row?.startTime ? new Date(row.startTime) : null;
  const end = row?.endTime ? new Date(row.endTime) : null;

  const hasValidStart = isValidDate(start);
  const hasValidEnd = isValidDate(end);

  const fallbackView = [{ key: "view", label: "View", tone: "ghost" }];

  switch (s) {
    case "PENDING": {
      if (hasValidStart && now > start) {
        return fallbackView;
      }

      return [
        { key: "approve", label: "Approve", tone: "primary" },
        { key: "reject", label: "Reject", tone: "danger" },
        { key: "cancel", label: "Cancel", tone: "ghost" },
      ];
    }

    case "CONFIRMED": {
      const actions = [];

      if (hasValidStart) {
        const earliestStart = addMinutes(start, -15);
        const latestStart = addMinutes(start, 15);
        const canStart = now >= earliestStart && now <= latestStart;

        if (canStart) {
          actions.push({ key: "start", label: "Start", tone: "primary" });
        }

        if (now < start) {
          actions.push({ key: "cancel", label: "Cancel", tone: "ghost" });
        }
      }

      return actions.length > 0 ? actions : fallbackView;
    }

    case "IN_PLAY": {
      if (!hasValidEnd) return fallbackView;

      const earliestComplete = addMinutes(end, -15);
      const latestComplete = addMinutes(end, 15);
      const canComplete = now >= earliestComplete && now <= latestComplete;

      if (!canComplete) return fallbackView;

      return [{ key: "complete", label: "Complete", tone: "primary" }];
    }

    case "COMPLETED":
    case "REJECTED":
    case "CANCELLED":
    default:
      return fallbackView;
  }
}

function toActionPayload(actionKey) {
  switch (actionKey) {
    case "approve":
      return { action: "APPROVE" };
    case "reject":
      return { action: "REJECT" };
    case "cancel":
      return { action: "CANCEL" };
    case "start":
      return { action: "START" };
    case "complete":
      return { action: "COMPLETE" };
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

  const [assignedStaff, setAssignedStaff] = useState([]);
  const [staffLoading, setStaffLoading] = useState(false);
  const [staffActionLoadingId, setStaffActionLoadingId] = useState(null);

  const [assignModalOpen, setAssignModalOpen] = useState(false);
  const [staffCandidates, setStaffCandidates] = useState([]);
  const [candidateLoading, setCandidateLoading] = useState(false);
  const [candidateKeyword, setCandidateKeyword] = useState("");
  const [selectedStaffId, setSelectedStaffId] = useState("");
  const [assignNote, setAssignNote] = useState("");
  const [assignSubmitting, setAssignSubmitting] = useState(false);

  const isFetchingRef = useRef(false);
  const mountedRef = useRef(true);

  const loadBookings = useCallback(async () => {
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
      if (mountedRef.current) setLoading(false);
      isFetchingRef.current = false;
    }
  }, [courtId]);

  const loadAssignedStaff = useCallback(async () => {
    if (!courtId) return;

    try {
      setStaffLoading(true);
      const res = await getCourtStaffAssignments({ courtId });
      if (!mountedRef.current) return;

      setAssignedStaff(Array.isArray(res?.data?.items) ? res.data.items : []);
    } catch (error) {
      if (!mountedRef.current) return;
      setAssignedStaff([]);
    } finally {
      if (mountedRef.current) setStaffLoading(false);
    }
  }, [courtId]);

  const loadStaffCandidates = useCallback(
    async (keyword = "") => {
      try {
        setCandidateLoading(true);
        const res = await getAssignableStaffUsers({ keyword });
        if (!mountedRef.current) return;

        const items = Array.isArray(res?.data?.items) ? res.data.items : [];
        setStaffCandidates(items);

        if (!selectedStaffId && items.length > 0) {
          setSelectedStaffId(items[0].userId);
        }
      } catch (error) {
        if (!mountedRef.current) return;
        setStaffCandidates([]);
      } finally {
        if (mountedRef.current) setCandidateLoading(false);
      }
    },
    [selectedStaffId]
  );

  useEffect(() => {
    mountedRef.current = true;

    Promise.all([loadBookings(), loadAssignedStaff()]);

    return () => {
      mountedRef.current = false;
    };
  }, [loadBookings, loadAssignedStaff]);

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

  const openAssignModal = async () => {
    setAssignModalOpen(true);
    setCandidateKeyword("");
    setAssignNote("");
    setSelectedStaffId("");
    await loadStaffCandidates("");
  };

  const closeAssignModal = () => {
    if (assignSubmitting) return;
    setAssignModalOpen(false);
    setCandidateKeyword("");
    setAssignNote("");
    setSelectedStaffId("");
    setStaffCandidates([]);
  };

  const onSearchCandidate = async (e) => {
    e.preventDefault();
    await loadStaffCandidates(candidateKeyword.trim());
  };

  const onAssignStaff = async () => {
    const actorId = getCurrentUserId();
    if (!actorId) {
      alert("Current user not found. Please sign in again.");
      return;
    }

    if (!courtId || !selectedStaffId) {
      alert("Please select a staff member.");
      return;
    }

    try {
      setAssignSubmitting(true);

      const res = await assignCourtStaff({
        courtId,
        userId: selectedStaffId,
        actorId,
        note: assignNote,
      });

      if (!res?.success) {
        throw new Error(res?.message || "Failed to assign staff");
      }

      await loadAssignedStaff();
      closeAssignModal();
    } catch (error) {
      alert(error?.message || "Failed to assign staff");
    } finally {
      setAssignSubmitting(false);
    }
  };

  const onDeactivateStaff = async (assignmentId) => {
    const actorId = getCurrentUserId();
    if (!actorId) {
      alert("Current user not found. Please sign in again.");
      return;
    }

    const ok = window.confirm("Do you want to deactivate this staff assignment?");
    if (!ok) return;

    try {
      setStaffActionLoadingId(assignmentId);

      const res = await deactivateCourtStaff({
        assignmentId,
        actorId,
        note: "Deactivated by owner/admin from court page",
      });

      if (!res?.success) {
        throw new Error(res?.message || "Failed to deactivate staff");
      }

      await loadAssignedStaff();
    } catch (error) {
      alert(error?.message || "Failed to deactivate staff");
    } finally {
      setStaffActionLoadingId(null);
    }
  };

  const onAction = async (actionKey, row) => {
    if (actionKey === "view") {
      alert(`Booking Item: ${row.bookingItemId}\nOrder: ${row.bookingOrderId}`);
      return;
    }

    if (loading || actionLoadingId) return;

    const payload = toActionPayload(actionKey);
    if (!payload) return;

    try {
      setActionLoadingId(row.bookingItemId);

      const res = await updateBookingItemStatus(row.bookingItemId, payload);

      if (!res?.success) {
        throw new Error(res?.message || "Failed to update booking item status");
      }

      await loadBookings();
    } catch (error) {
      alert(error?.message || "Failed to update booking item status");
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

        <div className={styles.headingRow}>
          <div className={styles.heading}>
            <h1>Bookings - {courtName}</h1>
            <p>View all booking items and manage staff for this court</p>
          </div>

          <button
            type="button"
            className={`${styles.actionBtn} ${styles.primary}`}
            onClick={openAssignModal}
            disabled={loading || staffLoading || !!staffActionLoadingId}
          >
            Assign Staff
          </button>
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

        <section className={styles.staffCard}>
          <div className={styles.sectionHead}>
            <div>
              <h2 className={styles.sectionTitle}>Assigned Staff</h2>
              <p className={styles.sectionSub}>Current active staff assignments for this court</p>
            </div>
          </div>

          {staffLoading ? (
            <div className={styles.emptyBlock}>Loading assigned staff...</div>
          ) : assignedStaff.length === 0 ? (
            <div className={styles.emptyBlock}>No staff assigned to this court</div>
          ) : (
            <div className={styles.staffGrid}>
              {assignedStaff.map((item) => {
                const busy = staffActionLoadingId === item.assignmentId;

                return (
                  <article key={item.assignmentId} className={styles.staffItem}>
                    <div className={styles.staffInfo}>
                      <div className={styles.staffName}>{item.fullName || "Unknown staff"}</div>
                      <div className={styles.staffMeta}>{item.email || "-"}</div>
                      <div className={styles.staffMeta}>
                        Assigned at: {formatDateTimeText(item.assignedAt)}
                      </div>
                      {item.note ? <div className={styles.staffNote}>{item.note}</div> : null}
                    </div>

                    <button
                      type="button"
                      className={`${styles.actionBtn} ${styles.ghost}`}
                      onClick={() => onDeactivateStaff(item.assignmentId)}
                      disabled={!!staffActionLoadingId}
                    >
                      {busy ? "Processing..." : "Deactivate"}
                    </button>
                  </article>
                );
              })}
            </div>
          )}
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
                    const actions = getRowActions(row);
                    const isSubmitting = actionLoadingId === row.bookingItemId;
                    const disableRow = loading || !!actionLoadingId;

                    return (
                      <tr key={row.bookingItemId}>
                        <td className={styles.bookingId}>
                          {String(row.bookingItemId).slice(0, 8).toUpperCase()}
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

      {assignModalOpen ? (
        <div className={styles.modalOverlay} onClick={closeAssignModal}>
          <div className={styles.modalCard} onClick={(e) => e.stopPropagation()}>
            <div className={styles.modalHead}>
              <div>
                <h3 className={styles.modalTitle}>Assign Staff</h3>
                <p className={styles.modalSub}>Select a staff user to assign to {courtName}</p>
              </div>

              <button
                type="button"
                className={`${styles.actionBtn} ${styles.ghost}`}
                onClick={closeAssignModal}
                disabled={assignSubmitting}
              >
                Close
              </button>
            </div>

            <form className={styles.searchRow} onSubmit={onSearchCandidate}>
              <input
                type="text"
                value={candidateKeyword}
                onChange={(e) => setCandidateKeyword(e.target.value)}
                className={styles.input}
                placeholder="Search by name or email"
              />
              <button
                type="submit"
                className={`${styles.actionBtn} ${styles.ghost}`}
                disabled={candidateLoading || assignSubmitting}
              >
                {candidateLoading ? "Searching..." : "Search"}
              </button>
            </form>

            <div className={styles.candidateList}>
              {candidateLoading ? (
                <div className={styles.emptyBlock}>Loading staff users...</div>
              ) : staffCandidates.length === 0 ? (
                <div className={styles.emptyBlock}>No staff users found</div>
              ) : (
                staffCandidates.map((staff) => (
                  <label key={staff.userId} className={styles.candidateItem}>
                    <input
                      type="radio"
                      name="staffCandidate"
                      value={staff.userId}
                      checked={selectedStaffId === staff.userId}
                      onChange={() => setSelectedStaffId(staff.userId)}
                    />
                    <div>
                      <div className={styles.staffName}>{staff.fullName || "Unknown staff"}</div>
                      <div className={styles.staffMeta}>{staff.email || "-"}</div>
                    </div>
                  </label>
                ))
              )}
            </div>

            <div className={styles.formGroup}>
              <label className={styles.label}>Note</label>
              <textarea
                rows={3}
                value={assignNote}
                onChange={(e) => setAssignNote(e.target.value)}
                className={styles.textarea}
                placeholder="Optional note"
              />
            </div>

            <div className={styles.modalActions}>
              <button
                type="button"
                className={`${styles.actionBtn} ${styles.ghost}`}
                onClick={closeAssignModal}
                disabled={assignSubmitting}
              >
                Cancel
              </button>
              <button
                type="button"
                className={`${styles.actionBtn} ${styles.primary}`}
                onClick={onAssignStaff}
                disabled={assignSubmitting || !selectedStaffId}
              >
                {assignSubmitting ? "Assigning..." : "Confirm Assign"}
              </button>
            </div>
          </div>
        </div>
      ) : null}

      <CourtFooter />
    </div>
  );
}