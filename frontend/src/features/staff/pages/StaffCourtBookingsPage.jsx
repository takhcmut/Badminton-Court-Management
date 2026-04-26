import { useEffect, useMemo, useState, useCallback, useRef } from "react";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import BookingsStats from "../components/BookingsStats";
import { BookingCard } from "../components/BookingCard";
import { CheckinQrScannerModal } from "../components/CheckinQrScannerModal";
import {
  getCourtBookingItems,
  updateBookingItemStatus,
  scanCheckinQr,
  settleCheckoutPayment,
} from "../../booking/api/bookingApi";
import {
  getCourtStaffAssignments,
  getMyCourts,
  getMyManagedCourt,
} from "../api/staffApi";
import { getEvents } from "../../event/api/eventApi";
import styles from "./StaffCourtBookingsPage.module.css";
import { getCurrentUserId } from "../../auth/utils/authStorage";

const CHECKIN_LATE_LIMIT_MINUTES = 15;

const CHECKIN_ALLOWED_STATUSES = ["CONFIRMED"];
const SETTLEMENT_ALLOWED_STATUSES = ["CHECKED_OUT"];

const ACTION_STATUS_RULES = {
  CONFIRM: ["PENDING"],
  CANCEL: ["PENDING", "CONFIRMED"],
  CHECK_IN: ["CONFIRMED"],
  START_PLAYING: ["CHECKED_IN"],
  CHECK_OUT: ["IN_PLAY"],
  COMPLETE: ["CHECKED_OUT"],
};

function normalizeDisplayDate(value) {
  if (!value) return "";
  return String(value).trim();
}

function parseDateTime(value) {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

function getBookingStartDate(booking) {
  return (
    parseDateTime(booking?.startTime) ||
    parseDateTime(booking?.bookingStartTime) ||
    parseDateTime(booking?.startAt) ||
    parseDateTime(booking?.startDateTime)
  );
}

function getBookingEndDate(booking) {
  return (
    parseDateTime(booking?.endTime) ||
    parseDateTime(booking?.bookingEndTime) ||
    parseDateTime(booking?.endAt) ||
    parseDateTime(booking?.endDateTime)
  );
}

function getMinutesDiff(fromDate, toDate) {
  if (!(fromDate instanceof Date) || !(toDate instanceof Date)) return null;
  return Math.floor((toDate.getTime() - fromDate.getTime()) / 60000);
}

function getBookingRuntimeMeta(booking) {
  const now = new Date();
  const startDate = getBookingStartDate(booking);
  const endDate = getBookingEndDate(booking);

  const minutesFromStart = startDate ? getMinutesDiff(startDate, now) : null;
  const minutesToStart = startDate ? getMinutesDiff(now, startDate) : null;
  const minutesAfterEnd = endDate ? getMinutesDiff(endDate, now) : null;

  const isStarted = typeof minutesFromStart === "number" && minutesFromStart >= 0;
  const isEnded = typeof minutesAfterEnd === "number" && minutesAfterEnd >= 0;

  const isCheckinExpired =
    typeof minutesFromStart === "number" &&
    minutesFromStart > CHECKIN_LATE_LIMIT_MINUTES;

  return {
    now,
    startDate,
    endDate,
    minutesFromStart,
    minutesToStart,
    minutesAfterEnd,
    isStarted,
    isEnded,
    isCheckinExpired,
  };
}

function getCheckinValidation(booking) {
  const status = String(booking?.status || "").trim().toUpperCase();
  const runtime = getBookingRuntimeMeta(booking);

  if (!booking?.bookingItemId) {
    return { valid: false, message: "Booking item is missing." };
  }

  if (!CHECKIN_ALLOWED_STATUSES.includes(status)) {
    return {
      valid: false,
      message: `Only ${CHECKIN_ALLOWED_STATUSES.join(", ")} bookings can be checked in.`,
    };
  }

  if (!runtime.startDate) {
    return {
      valid: false,
      message: "Booking start time is missing, cannot check in.",
    };
  }

  if (runtime.isCheckinExpired) {
    return {
      valid: false,
      message: `Check-in is blocked because the booking is more than ${CHECKIN_LATE_LIMIT_MINUTES} minutes late.`,
    };
  }

  return { valid: true, message: "" };
}

function getSettlementValidation(booking) {
  const status = String(booking?.status || "").trim().toUpperCase();
  const runtime = getBookingRuntimeMeta(booking);

  if (!booking?.bookingItemId) {
    return { valid: false, message: "Booking item is missing." };
  }

  if (!SETTLEMENT_ALLOWED_STATUSES.includes(status)) {
    return {
      valid: false,
      message: `Settlement is only allowed for ${SETTLEMENT_ALLOWED_STATUSES.join(", ")} bookings.`,
    };
  }

  if (!runtime.startDate) {
    return {
      valid: false,
      message: "Booking time is missing, cannot settle checkout.",
    };
  }

  if (!runtime.isStarted) {
    return {
      valid: false,
      message: "Cannot settle checkout before booking start time.",
    };
  }

  return { valid: true, message: "" };
}

function getActionValidation(booking, action) {
  const normalizedAction = String(action || "").trim().toUpperCase();
  const status = String(booking?.status || "").trim().toUpperCase();
  const runtime = getBookingRuntimeMeta(booking);

  if (!normalizedAction) {
    return { valid: false, message: "Action is required." };
  }

  if (!booking?.bookingItemId) {
    return { valid: false, message: "Booking item is missing." };
  }

  const allowedStatuses = ACTION_STATUS_RULES[normalizedAction];
  if (Array.isArray(allowedStatuses) && !allowedStatuses.includes(status)) {
    return {
      valid: false,
      message: `Action "${normalizedAction}" is not allowed when booking is "${status}".`,
    };
  }

  if (normalizedAction === "CHECK_IN") {
    return getCheckinValidation(booking);
  }

  if (normalizedAction === "START_PLAYING") {
    if (!runtime.startDate) {
      return {
        valid: false,
        message: "Booking start time is missing, cannot start playing.",
      };
    }

    if (!runtime.isStarted) {
      return {
        valid: false,
        message: "Cannot start playing before booking start time.",
      };
    }
  }

  if (normalizedAction === "CHECK_OUT") {
    if (!runtime.startDate) {
      return {
        valid: false,
        message: "Booking time is missing, cannot check out.",
      };
    }

    if (!runtime.isStarted) {
      return {
        valid: false,
        message: "Cannot check out before booking start time.",
      };
    }
  }

  if (normalizedAction === "COMPLETE" && status !== "CHECKED_OUT") {
    return {
      valid: false,
      message: 'Only "CHECKED_OUT" bookings can be completed.',
    };
  }

  return { valid: true, message: "" };
}

function normalizeBookingItems(rawItems = [], extra = {}) {
  return rawItems.map((item) => ({
    ...item,
    ...extra,
    bookingItemId: item?.bookingItemId ?? item?.itemId ?? item?.id,
    courtName:
      item?.courtName ||
      item?.venueName ||
      extra?.courtName ||
      "Unknown Court",
  }));
}

function deriveBookingUiState(booking) {
  const status = String(booking?.status || "").trim().toUpperCase();
  const runtime = getBookingRuntimeMeta(booking);

  let blockReason = "";

  if (status === "CONFIRMED" && runtime.startDate && runtime.isCheckinExpired) {
    blockReason = `More than ${CHECKIN_LATE_LIMIT_MINUTES} minutes late, check-in is blocked.`;
  }

  return {
    ...booking,
    runtimeMeta: runtime,
    blockReason,
    canOpenCheckin: getCheckinValidation(booking).valid,
    canOpenSettlement: getSettlementValidation(booking).valid,
  };
}

function deriveStats(items = []) {
  return {
    total: items.length,
    pending: items.filter((x) => x.status === "PENDING").length,
    active: items.filter((x) =>
      ["CONFIRMED", "CHECKED_IN", "IN_PLAY", "CHECKED_OUT"].includes(x.status)
    ).length,
    completed: items.filter((x) => x.status === "COMPLETED").length,
  };
}

function sortBookings(items = []) {
  return [...items].sort((left, right) => {
    const leftStart = getBookingStartDate(left)?.getTime() ?? Number.MAX_SAFE_INTEGER;
    const rightStart = getBookingStartDate(right)?.getTime() ?? Number.MAX_SAFE_INTEGER;

    if (leftStart !== rightStart) return leftStart - rightStart;

    const leftCourt = String(left?.courtName || "");
    const rightCourt = String(right?.courtName || "");

    return leftCourt.localeCompare(rightCourt);
  });
}

function formatMoney(value) {
  return `${Number(value || 0).toLocaleString("en-US")} VND`;
}

function buildHeaderSubtitle({ viewMode, managedCourtsCount, displayDate, courtName }) {
  const datePart = displayDate ? ` • ${displayDate}` : "";

  if (viewMode === "ADMIN" || viewMode === "OWNER") {
    if (managedCourtsCount <= 1) {
      return `Managed court${datePart}`;
    }
    return `Managed courts (${managedCourtsCount})${datePart}`;
  }

  return `${courtName || "Assigned court"}${datePart}`;
}

export function StaffCourtBookingsPage() {
  const [viewMode, setViewMode] = useState("STAFF");
  const [displayDate, setDisplayDate] = useState("");
  const [courtName, setCourtName] = useState("");
  const [managedCourtsCount, setManagedCourtsCount] = useState(0);
  const [courtSections, setCourtSections] = useState([]);
  const [items, setItems] = useState([]);
  const [stats, setStats] = useState({
    total: 0,
    pending: 0,
    active: 0,
    completed: 0,
  });
  const [managedEvents, setManagedEvents] = useState([]);

  const [loadingPage, setLoadingPage] = useState(true);
  const [error, setError] = useState("");
  const [emptyMessage, setEmptyMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [toast, setToast] = useState(null);
  const [processingId, setProcessingId] = useState("");
  const [checkinScannerOpen, setCheckinScannerOpen] = useState(false);
  const [submittingCheckin, setSubmittingCheckin] = useState(false);
  const [activeCheckinBooking, setActiveCheckinBooking] = useState(null);

  const [settlementModal, setSettlementModal] = useState({
    open: false,
    bookingItemId: "",
    bookingLabel: "",
    finalAmount: "",
  });

  const [settlementResult, setSettlementResult] = useState(null);
  const settlementSubmittingRef = useRef(false);
  const [settlementSubmitting, setSettlementSubmitting] = useState(false);

  const closeSettlementModal = () => {
    if (settlementSubmittingRef.current) return;
    setSettlementModal({
      open: false,
      bookingItemId: "",
      bookingLabel: "",
      finalAmount: "",
    });
    setSettlementResult(null);
    settlementSubmittingRef.current = false;
    setSettlementSubmitting(false);
  };

  const closeCheckinModal = () => {
    if (submittingCheckin) return;
    setCheckinScannerOpen(false);
    setActiveCheckinBooking(null);
  };

  const showToast = useCallback((type, message) => {
    if (!message) return;
    setToast({ type, message });
  }, []);

  useEffect(() => {
    if (!toast?.message) return undefined;

    const timeoutId = window.setTimeout(() => {
      setToast(null);
    }, 3500);

    return () => window.clearTimeout(timeoutId);
  }, [toast]);

  const safeLoadCourtAssignments = useCallback(async (courtId) => {
    const res = await getCourtStaffAssignments({ courtId });

    if (!res?.success) {
      throw new Error(res?.message || `Failed to load staff assignments for court ${courtId}`);
    }

    const raw = res?.data;

    if (Array.isArray(raw)) return raw;
    if (Array.isArray(raw?.items)) return raw.items;
    if (Array.isArray(raw?.data)) return raw.data;

    throw new Error(`Invalid staff assignments response for court ${courtId}`);
  }, []);

  const loadOwnerAdminView = useCallback(
    async (courts) => {
      const sections = await Promise.all(
        courts.map(async (court) => {
          const [bookingsRes, assignments] = await Promise.all([
            getCourtBookingItems({
              courtId: court.id,
              status: "",
              from: "",
              to: "",
            }),
            safeLoadCourtAssignments(court.id),
          ]);

          const details = bookingsRes?.success ? bookingsRes?.data || {} : {};
          const bookingItems = Array.isArray(details?.items) ? details.items : [];

          const normalizedItems = sortBookings(
            normalizeBookingItems(bookingItems, {
              courtId: court.id,
              courtName: court.name,
            }).map(deriveBookingUiState)
          );

          return {
            courtId: court.id,
            courtName: court.name || "Unknown Court",
            staffAssignments: assignments,
            items: normalizedItems,
            bookingDate:
              normalizeDisplayDate(details?.bookingDate) ||
              normalizeDisplayDate(
                normalizedItems
                  .map((item) => item?.startTime)
                  .filter(Boolean)
                  .sort()[0]
              ),
          };
        })
      );

      const allItems = sortBookings(
        sections.flatMap((section) => section.items || [])
      );

      const firstDisplayDate =
        normalizeDisplayDate(
          sections.find((section) => section?.bookingDate)?.bookingDate
        ) || "";

      setViewMode("ADMIN");
      setManagedCourtsCount(courts.length);
      setCourtSections(sections);
      setItems(allItems);
      setCourtName("");
      setDisplayDate(firstDisplayDate);
      setStats(deriveStats(allItems));
    },
    [safeLoadCourtAssignments]
  );

  const loadStaffView = useCallback(
    async (managedCourt) => {
      const [bookingsRes, assignments] = await Promise.all([
        getCourtBookingItems({
          courtId: managedCourt.courtId,
          status: "",
          from: "",
          to: "",
        }),
        safeLoadCourtAssignments(managedCourt.courtId),
      ]);

      if (!bookingsRes?.success) {
        throw new Error(bookingsRes?.message || "Failed to load bookings.");
      }

      const details = bookingsRes?.data || {};
      const bookingItems = Array.isArray(details?.items) ? details.items : [];

      const normalizedItems = sortBookings(
        normalizeBookingItems(bookingItems, {
          courtId: managedCourt.courtId,
          courtName: managedCourt.courtName,
        }).map(deriveBookingUiState)
      );

      setViewMode("STAFF");
      setManagedCourtsCount(1);
      setCourtSections([
        {
          courtId: managedCourt.courtId,
          courtName: managedCourt.courtName || "Unknown Court",
          staffAssignments: assignments,
          items: normalizedItems,
          bookingDate:
            normalizeDisplayDate(details?.bookingDate) ||
            normalizeDisplayDate(
              normalizedItems
                .map((item) => item?.startTime)
                .filter(Boolean)
                .sort()[0]
            ),
        },
      ]);
      setItems(normalizedItems);
      setCourtName(
        managedCourt.courtName ||
        details?.courtName ||
        normalizedItems?.[0]?.courtName ||
        ""
      );
      setDisplayDate(
        normalizeDisplayDate(details?.bookingDate) ||
        normalizeDisplayDate(
          normalizedItems
            .map((item) => item?.startTime)
            .filter(Boolean)
            .sort()[0]
        )
      );
      setStats(deriveStats(normalizedItems));
    },
    [safeLoadCourtAssignments]
  );

  const reloadBookings = useCallback(
    async ({ keepLoading = false } = {}) => {
      try {
        if (keepLoading) {
          setLoadingPage(true);
        }

        setError("");
        setEmptyMessage("");

        const myCourtsRes = await getMyCourts({ page: 0, size: 100 });
        const ownedCourts = Array.isArray(myCourtsRes?.data?.items)
          ? myCourtsRes.data.items
          : [];

        if (myCourtsRes?.success && ownedCourts.length > 0) {
          await loadOwnerAdminView(ownedCourts);
          return;
        }

        const managedCourtRes = await getMyManagedCourt();

        if (!managedCourtRes?.success || !managedCourtRes?.data?.courtId) {
          const message = "You have not been assigned to any court yet.";
          setEmptyMessage(message);
          setCourtSections([]);
          setItems([]);
          setStats({ total: 0, pending: 0, active: 0, completed: 0 });
          return;
        }

        await loadStaffView(managedCourtRes.data);
      } catch (err) {
        const message = err?.message || "Failed to load bookings.";
        setError(message);
        setEmptyMessage("");
        showToast("error", message);
      } finally {
        if (keepLoading) {
          setLoadingPage(false);
        }
      }
    },
    [loadOwnerAdminView, loadStaffView, showToast]
  );

  useEffect(() => {
    reloadBookings({ keepLoading: true });
  }, [reloadBookings]);

  useEffect(() => {
    let cancelled = false;
    getEvents("managed").then((res) => {
      if (cancelled) return;
      setManagedEvents(res?.success && Array.isArray(res.data) ? res.data.slice(0, 4) : []);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  async function handleAction(bookingItemId, action) {
    try {
      const booking = items.find(
        (item) => String(item?.bookingItemId) === String(bookingItemId)
      );

      const validation = getActionValidation(booking, action);
      if (!validation.valid) {
        setError(validation.message);
        setSuccessMessage("");
        showToast("error", validation.message);
        return;
      }

      setProcessingId(bookingItemId);
      setError("");
      setSuccessMessage("");

      const actorUserId = getCurrentUserId();
      const res = await updateBookingItemStatus(bookingItemId, {
        action,
        actorUserId,
      });

      if (!res?.success) {
        const message = res?.message || "Failed to update booking status.";
        setError(message);
        showToast("error", message);
        return;
      }

      setSuccessMessage("Booking status updated successfully.");
      showToast("success", "Booking status updated successfully.");
      await reloadBookings();
    } catch (err) {
      const message = err?.message || "Failed to update booking status.";
      setError(message);
      showToast("error", message);
    } finally {
      setProcessingId("");
    }
  }

  function openCheckinModal(booking) {
    const validation = getCheckinValidation(booking);

    if (!validation.valid) {
      setError(validation.message);
      setSuccessMessage("");
      showToast("error", validation.message);
      return;
    }

    setError("");
    setSuccessMessage("");
    setActiveCheckinBooking(booking);
    setCheckinScannerOpen(true);
  }

  async function handleScanQr(scannedToken) {
    try {
      const token = String(scannedToken || "").trim();
      const expectedBookingItemId = activeCheckinBooking?.bookingItemId;

      if (!token) return;

      if (!expectedBookingItemId) {
        const message = "Missing selected booking for check-in.";
        setError(message);
        showToast("error", message);
        return;
      }

      const validation = getCheckinValidation(activeCheckinBooking);
      if (!validation.valid) {
        setError(validation.message);
        showToast("error", validation.message);
        return;
      }

      setSubmittingCheckin(true);
      setProcessingId(expectedBookingItemId);
      setError("");
      setSuccessMessage("");

      const res = await scanCheckinQr(token, expectedBookingItemId);

      if (!res?.success) {
        const message = res?.message || "Check-in failed.";
        setError(message);
        showToast("error", message);
        return;
      }

      const scannedBookingItemId =
        res?.data?.bookingItemId ??
        res?.data?.itemId ??
        res?.data?.id ??
        res?.data?.booking?.bookingItemId;

      if (
        scannedBookingItemId &&
        String(scannedBookingItemId) !== String(expectedBookingItemId)
      ) {
        const message = "Scanned QR does not match the selected booking.";
        setError(message);
        showToast("error", message);
        return;
      }

      setCheckinScannerOpen(false);
      setActiveCheckinBooking(null);
      const message =
        res?.message || "Check-in successful. Booking status has been updated.";
      setSuccessMessage(message);
      showToast("success", message);
      await reloadBookings();
    } catch (err) {
      const message = err?.message || "Check-in failed.";
      setError(message);
      showToast("error", message);
    } finally {
      setSubmittingCheckin(false);
      setProcessingId("");
    }
  }

  function openSettlementModal(booking) {
    const validation = getSettlementValidation(booking);

    if (!validation.valid) {
      setError(validation.message);
      setSuccessMessage("");
      showToast("error", validation.message);
      return;
    }

    setSettlementResult(null);
    settlementSubmittingRef.current = false;
    setSettlementSubmitting(false);
    setSettlementModal({
      open: true,
      bookingItemId: booking?.bookingItemId || "",
      bookingLabel:
        booking?.bookingOrderId || booking?.bookingItemId || booking?.id || "",
      finalAmount: booking?.price ? String(Number(booking.price)) : "",
    });
  }

  async function handleConfirmSettlement() {
    try {
      if (settlementSubmittingRef.current) {
        return;
      }

      if (settlementResult?.settlementStatus === "COMPLETED") {
        return;
      }

      if (settlementResult?.settlementStatus === "PENDING_PAYMENT") {
        return;
      }

      const bookingItemId = settlementModal.bookingItemId;
      const finalAmount = Number(settlementModal.finalAmount || 0);
      const booking = items.find(
        (item) => String(item?.bookingItemId) === String(bookingItemId)
      );

      const validation = getSettlementValidation(booking);
      if (!validation.valid) {
        setError(validation.message);
        showToast("error", validation.message);
        return;
      }

      if (!bookingItemId) {
        const message = "Booking item is required.";
        setError(message);
        showToast("error", message);
        return;
      }

      if (!Number.isFinite(finalAmount) || finalAmount < 0) {
        const message = "Final amount must be a valid non-negative number.";
        setError(message);
        showToast("error", message);
        return;
      }

      settlementSubmittingRef.current = true;
      setSettlementSubmitting(true);
      setProcessingId(bookingItemId);
      setError("");
      setSuccessMessage("");

      const res = await settleCheckoutPayment(bookingItemId, {
        finalAmount,
      });

      if (!res?.success) {
        const message = res?.message || "Failed to settle checkout.";
        setError(message);
        showToast("error", message);
        return;
      }

      const resultData = res?.data || null;
      setSettlementResult(resultData);
      const message = res?.message || "Checkout settlement completed.";
      setSuccessMessage(message);
      showToast("success", message);
      await reloadBookings();

      // Auto-close modal when settlement is fully completed (no pending payment)
      if (resultData?.settlementStatus === "COMPLETED") {
        window.setTimeout(() => {
          closeSettlementModal();
        }, 1500);
      }
    } catch (err) {
      const message = err?.message || "Failed to settle checkout.";
      setError(message);
      showToast("error", message);
    } finally {
      settlementSubmittingRef.current = false;
      setSettlementSubmitting(false);
      setProcessingId("");
    }
  }

  const headerSubtitle = useMemo(
    () =>
      buildHeaderSubtitle({
        viewMode,
        managedCourtsCount,
        displayDate,
        courtName,
      }),
    [viewMode, managedCourtsCount, displayDate, courtName]
  );

  const derivedStatsMemo = useMemo(() => deriveStats(items), [items]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        {toast?.message ? (
          <div
            className={`${styles.toast} ${toast.type === "error" ? styles.toastError : styles.toastSuccess
              }`}
            role="alert"
          >
            {toast.message}
          </div>
        ) : null}

        <section className={styles.hero}>
          <h1 className={styles.pageTitle}>Staff Booking Management</h1>
          <p className={styles.pageDate}>{headerSubtitle}</p>
        </section>

        <BookingsStats stats={items.length ? derivedStatsMemo : stats} />

        <section className={styles.toolCard}>
          <div className={styles.toolCardHeader}>
            <h2 className={styles.toolCardTitle}>Managed Events</h2>
            <p className={styles.toolCardDesc}>Events you can organize or update.</p>
          </div>
          {managedEvents.length ? (
            <div className={styles.eventList}>
              {managedEvents.map((event) => (
                <div key={event.id} className={styles.eventItem}>
                  <div>
                    <div className={styles.eventTitle}>{event.title || "Event"}</div>
                    <div className={styles.eventMeta}>{normalizeDisplayDate(event.startDatetime) || event.location || ""}</div>
                  </div>
                  <div className={styles.eventStatus}>{String(event.status || "").replaceAll("_", " ")}</div>
                </div>
              ))}
            </div>
          ) : (
            <div className={styles.stateBox}>No managed events found.</div>
          )}
        </section>

        {loadingPage ? (
          <div className={styles.stateBox}>Loading bookings...</div>
        ) : null}

        {error ? <div className={styles.errorBox}>{error}</div> : null}

        {successMessage ? (
          <div className={styles.successBox}>{successMessage}</div>
        ) : null}

        {!loadingPage && !error && !courtSections.length ? (
          <div className={styles.stateBox}>
            {emptyMessage || "No managed courts found."}
          </div>
        ) : null}

        {!loadingPage && !error && courtSections.length ? (
          <section className={styles.listSection}>
            {courtSections.map((section) => {
              const staffAssignments = Array.isArray(section?.staffAssignments)
                ? section.staffAssignments
                : [];

              return (
                <div key={section.courtId} className={styles.bookingWrap}>
                  <div className={styles.courtSectionHeader}>
                    <div className={styles.courtSectionTop}>
                      <div className={styles.courtTitleGroup}>
                        <div className={styles.courtIconBox} aria-hidden="true">
                          <svg
                            viewBox="0 0 24 24"
                            fill="none"
                            className={styles.courtIcon}
                            xmlns="http://www.w3.org/2000/svg"
                          >
                            <path
                              d="M3 10.75C3 8.12665 3 6.81498 3.76924 5.90749C4.53848 5 5.77797 5 8.25694 5H15.7431C18.222 5 19.4615 5 20.2308 5.90749C21 6.81498 21 8.12665 21 10.75V13.25C21 15.8734 21 17.185 20.2308 18.0925C19.4615 19 18.222 19 15.7431 19H8.25694C5.77797 19 4.53848 19 3.76924 18.0925C3 17.185 3 15.8734 3 13.25V10.75Z"
                              stroke="currentColor"
                              strokeWidth="1.7"
                            />
                            <path
                              d="M7 8.5H17"
                              stroke="currentColor"
                              strokeWidth="1.7"
                              strokeLinecap="round"
                            />
                            <path
                              d="M7.5 15.5C8.32843 15.5 9 14.8284 9 14C9 13.1716 8.32843 12.5 7.5 12.5C6.67157 12.5 6 13.1716 6 14C6 14.8284 6.67157 15.5 7.5 15.5Z"
                              fill="currentColor"
                            />
                            <path
                              d="M16.5 15.5C17.3284 15.5 18 14.8284 18 14C18 13.1716 17.3284 12.5 16.5 12.5C15.6716 12.5 15 13.1716 15 14C15 14.8284 15.6716 15.5 16.5 15.5Z"
                              fill="currentColor"
                            />
                            <path
                              d="M12 8.5V19"
                              stroke="currentColor"
                              strokeWidth="1.7"
                              strokeLinecap="round"
                              opacity="0.5"
                            />
                          </svg>
                        </div>

                        <div className={styles.courtTitleText}>
                          <h2 className={styles.courtSectionTitle}>
                            {section.courtName || "Unknown Court"}
                          </h2>
                          <p className={styles.courtSectionSubtext}>
                            Booking schedule for this court
                          </p>
                        </div>
                      </div>

                      <div className={styles.courtScheduleBadge}>Court Schedule</div>
                    </div>

                    <div className={styles.courtSectionBottom}>
                      <div className={styles.courtStaffLabel}>
                        {viewMode === "ADMIN" || viewMode === "OWNER"
                          ? "Staff in charge"
                          : "Assigned staff"}
                      </div>

                      <div className={styles.courtStaffList}>
                        {staffAssignments.length ? (
                          staffAssignments.map((staff, index) => (
                            <span
                              key={`${section.courtId}-${staff?.id || staff?.email || index}`}
                              className={styles.staffChip}
                            >
                              {staff?.fullName || staff?.email || "Unnamed staff"}
                            </span>
                          ))
                        ) : (
                          <span className={styles.staffEmpty}>No active staff assigned</span>
                        )}
                      </div>
                    </div>
                  </div>

                  {section.items?.length ? (
                    section.items.map((booking) => (
                      <div key={booking.bookingItemId} className={styles.bookingWrap}>
                        <BookingCard
                          booking={booking}
                          loading={processingId === booking.bookingItemId}
                          blockReason={booking.blockReason}
                          canCheckin={booking.canOpenCheckin}
                          canCheckout={booking.canOpenSettlement}
                          onAction={(action) =>
                            handleAction(booking.bookingItemId, action)
                          }
                          onCheckout={() => openSettlementModal(booking)}
                          onCheckin={() => openCheckinModal(booking)}
                        />
                      </div>
                    ))
                  ) : (
                    <div className={styles.stateBox}>
                      No bookings found for this court.
                    </div>
                  )}
                </div>
              );
            })}
          </section>
        ) : null}

        <CheckinQrScannerModal
          open={checkinScannerOpen}
          booking={activeCheckinBooking}
          onClose={closeCheckinModal}
          onScanned={handleScanQr}
          submitting={submittingCheckin}
        />

        {settlementModal.open ? (
          <div className={styles.qrOverlay} onClick={closeSettlementModal}>
            <div
              className={styles.qrModal}
              onClick={(e) => e.stopPropagation()}
            >
              <div className={styles.qrModalHeader}>
                <h3 className={styles.modalTitle}>Checkout Settlement</h3>
                <button
                  type="button"
                  className={styles.closeButton}
                  onClick={closeSettlementModal}
                  disabled={settlementSubmitting}
                >
                  ×
                </button>
              </div>

              <div className={styles.metaItem}>
                <div className={styles.metaLabel}>Booking</div>
                <div className={styles.metaValue}>
                  {settlementModal.bookingLabel}
                </div>
              </div>

              <div className={styles.formGroup}>
                <label className={styles.metaLabel}>
                  Final bill amount (VND)
                </label>
                <input
                  type="number"
                  min="0"
                  className={`${styles.qrInput} ${styles.readOnlyInput}`}
                  value={settlementModal.finalAmount}
                  readOnly
                />
              </div>

              <div className={styles.modalActions}>
                <button
                  type="button"
                  className={styles.primaryButton}
                  disabled={
                    settlementSubmitting ||
                    processingId === settlementModal.bookingItemId ||
                    settlementResult?.settlementStatus === "COMPLETED" ||
                    settlementResult?.settlementStatus === "PENDING_PAYMENT"
                  }
                  onClick={handleConfirmSettlement}
                >
                  {settlementSubmitting || processingId === settlementModal.bookingItemId
                    ? "Processing..."
                    : settlementResult?.settlementStatus === "COMPLETED"
                    ? "Settlement Completed"
                    : settlementResult?.settlementStatus === "PENDING_PAYMENT"
                    ? "Payment Link Ready"
                    : "Confirm Settlement"}
                </button>
              </div>

              {settlementResult ? (
                <div className={styles.settlementBox}>
                  <div className={styles.settlementRow}>
                    <span>Final amount</span>
                    <strong>{formatMoney(settlementResult.finalAmount)}</strong>
                  </div>
                  <div className={styles.settlementRow}>
                    <span>Prepaid amount</span>
                    <strong>
                      {formatMoney(settlementResult.prepaidAmount)}
                    </strong>
                  </div>
                  <div className={styles.settlementRow}>
                    <span>Refund amount</span>
                    <strong>{formatMoney(settlementResult.refundAmount)}</strong>
                  </div>
                  <div className={styles.settlementRow}>
                    <span>Remaining amount</span>
                    <strong>
                      {formatMoney(settlementResult.remainingAmount)}
                    </strong>
                  </div>
                  <div className={styles.settlementRow}>
                    <span>Settlement status</span>
                    <strong>{settlementResult.settlementStatus || "-"}</strong>
                  </div>

                  {settlementResult.paymentUrl ? (
                    <div className={styles.modalActions}>
                      <button
                        type="button"
                        className={styles.primaryButton}
                        onClick={() =>
                          window.open(
                            settlementResult.paymentUrl,
                            "_blank",
                            "noopener,noreferrer"
                          )
                        }
                      >
                        Open VNPay Payment Page
                      </button>
                    </div>
                  ) : null}
                </div>
              ) : null}
            </div>
          </div>
        ) : null}
      </Container>

      <CourtFooter />
    </div>
  );
}
