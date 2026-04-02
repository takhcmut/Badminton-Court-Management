import { useEffect, useMemo, useState, useCallback } from "react";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { BookingsStats } from "../components/BookingStats";
import { BookingCard } from "../components/BookingCard";
import { CheckinQrScannerModal } from "../components/CheckinQrScannerModal";
import {
  getCourtBookingItems,
  updateBookingItemStatus,
  scanCheckinQr,
  settleCheckoutPayment,
} from "../../booking/api/bookingApi";
import { getMyManagedCourt } from "../api/staffApi";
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
      ["CONFIRMED", "CHECKED_IN", "IN_PLAY", "CHECKED_OUT"].includes(x.status)
    ).length,
    completed: items.filter((x) => x.status === "COMPLETED").length,
  };
}

function normalizeBookingItems(rawItems = []) {
  return rawItems.map((item) => ({
    ...item,
    bookingItemId: item?.bookingItemId ?? item?.itemId ?? item?.id,
  }));
}

function formatMoney(value) {
  return `${Number(value || 0).toLocaleString("en-US")} VND`;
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

  if (normalizedAction === "COMPLETE") {
    if (status !== "CHECKED_OUT") {
      return {
        valid: false,
        message: 'Only "CHECKED_OUT" bookings can be completed.',
      };
    }
  }

  return { valid: true, message: "" };
}

function deriveBookingUiState(booking) {
  const status = String(booking?.status || "").trim().toUpperCase();
  const runtime = getBookingRuntimeMeta(booking);

  let blockReason = "";

  if (status === "CONFIRMED" && runtime.startDate && runtime.isCheckinExpired) {
    blockReason = `Quá ${CHECKIN_LATE_LIMIT_MINUTES} phút nên không thể check-in`;
  }

  return {
    ...booking,
    runtimeMeta: runtime,
    blockReason,
    canOpenCheckin: getCheckinValidation(booking).valid,
    canOpenSettlement: getSettlementValidation(booking).valid,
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

  const closeSettlementModal = () => {
    setSettlementModal({
      open: false,
      bookingItemId: "",
      bookingLabel: "",
      finalAmount: "",
    });
    setSettlementResult(null);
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

  const reloadBookings = useCallback(
    async ({ keepLoading = false } = {}) => {
      try {
        if (keepLoading) {
          setLoadingPage(true);
        }

        setError("");

        const managedCourtRes = await getMyManagedCourt();

        if (!managedCourtRes?.success || !managedCourtRes?.data?.courtId) {
          const message =
            managedCourtRes?.message || "Managed court could not be found.";
          setError(message);
          showToast("error", message);
          return;
        }

        const managedCourt = managedCourtRes.data;
        const resolvedCourtId = managedCourt.courtId;

        setCourtName(managedCourt.courtName || "");

        const res = await getCourtBookingItems({
          courtId: resolvedCourtId,
          status: "",
          from: "",
          to: "",
        });

        if (!res?.success) {
          const message = res?.message || "Failed to load bookings.";
          setError(message);
          showToast("error", message);
          return;
        }

        const details = res?.data || {};
        const bookingItems = Array.isArray(details?.items) ? details.items : [];
        const normalizedItems = normalizeBookingItems(bookingItems).map(
          deriveBookingUiState
        );

        setItems(normalizedItems);
        setCourtName(
          managedCourt.courtName ||
            details?.courtName ||
            normalizedItems?.[0]?.courtName ||
            ""
        );
        setDisplayDate(
          normalizeDisplayDate(details?.bookingDate) ||
            getEarliestBookingDate(normalizedItems)
        );
        setStats(details?.stats || deriveStats(normalizedItems));
      } catch (err) {
        const message = err?.message || "Failed to load bookings.";
        setError(message);
        showToast("error", message);
      } finally {
        if (keepLoading) {
          setLoadingPage(false);
        }
      }
    },
    []
  );

  useEffect(() => {
    reloadBookings({ keepLoading: true });
  }, [reloadBookings]);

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

      setSettlementResult(res?.data || null);
      const message = res?.message || "Checkout settlement completed.";
      setSuccessMessage(message);
      showToast("success", message);
      await reloadBookings();
    } catch (err) {
      const message = err?.message || "Failed to settle checkout.";
      setError(message);
      showToast("error", message);
    } finally {
      setProcessingId("");
    }
  }

  const derivedStatsMemo = useMemo(() => deriveStats(items), [items]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        {toast?.message ? (
          <div
            className={`${styles.toast} ${
              toast.type === "error" ? styles.toastError : styles.toastSuccess
            }`}
            role="alert"
          >
            {toast.message}
          </div>
        ) : null}

        <section className={styles.hero}>
          <h1 className={styles.pageTitle}>Staff Booking Management</h1>
          <p className={styles.pageDate}>
            {courtName || "Unknown Court"}
            {displayDate ? ` • ${displayDate}` : ""}
          </p>
        </section>

        <BookingsStats stats={items.length ? derivedStatsMemo : stats} />

        {loadingPage ? (
          <div className={styles.stateBox}>Loading bookings...</div>
        ) : null}

        {error ? <div className={styles.errorBox}>{error}</div> : null}

        {successMessage ? (
          <div className={styles.successBox}>{successMessage}</div>
        ) : null}

        {!loadingPage && !error && !items.length ? (
          <div className={styles.stateBox}>No bookings found.</div>
        ) : null}

        {!loadingPage && items.length ? (
          <section className={styles.listSection}>
            {items.map((booking) => (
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
            ))}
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
                  disabled={processingId === settlementModal.bookingItemId}
                  onClick={handleConfirmSettlement}
                >
                  {processingId === settlementModal.bookingItemId
                    ? "Processing..."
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
                    <strong>
                      {settlementResult.settlementStatus || "-"}
                    </strong>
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
