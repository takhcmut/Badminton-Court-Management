import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  CalendarDays,
  Clock3,
  CreditCard,
  MapPin,
  QrCode,
  RefreshCcw,
  Users,
  X,
  AlertCircle,
} from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import {
  cancelBookingItem,
  getBookingCheckinQr,
  getMyBookings,
  respondBookingInvite,
  selfCancelBookingParticipation,
} from "../api/bookingApi";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import { BookingQrModal } from "../components/BookingQrModal";
import { BookingReviewForm } from "../../reviews/components/BookingReviewForm";

const bookingTabs = [
  { key: "ALL", label: "All Bookings" },
  { key: "CONFIRMED", label: "Upcoming" },
  { key: "COMPLETED", label: "Completed" },
  { key: "CANCELLED", label: "Cancelled" },
];

const statusMap = {
  PENDING: {
    label: "Pending",
    badgeClass:
      "bg-amber-100 text-amber-700 ring-1 ring-inset ring-amber-200",
  },
  CONFIRMED: {
    label: "Confirmed",
    badgeClass:
      "bg-emerald-100 text-emerald-700 ring-1 ring-inset ring-emerald-200",
  },
  CHECKED_IN: {
    label: "Checked In",
    badgeClass: "bg-sky-100 text-sky-700 ring-1 ring-inset ring-sky-200",
  },
  IN_PLAY: {
    label: "In Play",
    badgeClass:
      "bg-indigo-100 text-indigo-700 ring-1 ring-inset ring-indigo-200",
  },
  CHECKED_OUT: {
    label: "Checked Out",
    badgeClass:
      "bg-violet-100 text-violet-700 ring-1 ring-inset ring-violet-200",
  },
  COMPLETED: {
    label: "Completed",
    badgeClass: "bg-slate-100 text-slate-700 ring-1 ring-inset ring-slate-200",
  },
  CANCELLED: {
    label: "Cancelled",
    badgeClass: "bg-red-100 text-red-700 ring-1 ring-inset ring-red-200",
  },
  REJECTED: {
    label: "Rejected",
    badgeClass: "bg-rose-100 text-rose-700 ring-1 ring-inset ring-rose-200",
  },
};

const paymentStatusMap = {
  UNPAID: {
    label: "Unpaid",
    className: "bg-amber-50 text-amber-700 border border-amber-200",
  },
  PENDING: {
    label: "Payment Pending",
    className: "bg-yellow-50 text-yellow-700 border border-yellow-200",
  },
  PAID: {
    label: "Paid",
    className: "bg-emerald-50 text-emerald-700 border border-emerald-200",
  },
  FAILED: {
    label: "Payment Failed",
    className: "bg-red-50 text-red-700 border border-red-200",
  },
  CANCELLED: {
    label: "Payment Cancelled",
    className: "bg-slate-50 text-slate-700 border border-slate-200",
  },
};

function formatDate(date) {
  if (!date) return "-";
  return new Date(date).toLocaleDateString("en-GB", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  const s = new Date(start).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  const e = new Date(end).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  return `${s} - ${e}`;
}

function formatDateTime(value) {
  if (!value) return "-";
  return new Date(value).toLocaleString("en-GB");
}

function formatPrice(value) {
  const n = Number(value || 0);
  return `${n.toLocaleString("vi-VN")} VND`;
}

function getBookingItemId(booking) {
  return booking?.bookingItemId || null;
}

function getBookingDisplayCode(booking) {
  return (
    booking?.bookingCode ||
    booking?.bookingOrderCode ||
    booking?.bookingOrderId ||
    "-"
  );
}

function getActionState(booking) {
  const totalAmount =
    booking?.totalPrice ?? booking?.price ?? booking?.finalAmount ?? 0;

  const depositRequiredAmount =
    booking?.depositAmount ?? Math.floor(Number(totalAmount) * 0.5);

  const bookingItemId = getBookingItemId(booking);
  const hasItemContext = Boolean(bookingItemId);

  return {
    bookingItemId,
    hasItemContext,
    sessionUrl:
      booking?.sessionUrl ||
      (bookingItemId ? `/booking-session/${bookingItemId}` : null),
    depositRequiredAmount,
    canPayDeposit: hasItemContext && Boolean(booking?.canPayDeposit),
    canShowQr: hasItemContext && Boolean(booking?.canShowQr),
    canManage: hasItemContext && Boolean(booking?.canManage),
    canViewSession: hasItemContext,
    canCancel:
      hasItemContext &&
      Boolean(booking?.canCancel) &&
      booking?.status !== "COMPLETED" &&
      booking?.status !== "CANCELLED" &&
      booking?.status !== "REJECTED",
    canAcceptInvite: Boolean(booking?.canAcceptInvite && booking?.participationId),
    canSelfReject: Boolean(booking?.canSelfReject && booking?.participationId),
    canSelfCancel: Boolean(booking?.canSelfCancel && booking?.participationId),
    canPayShare: Boolean(booking?.canPayShare && booking?.participationId),
    isAwaitingApproval: booking?.status === "PENDING" && !booking?.participationId,
    isPlaying: booking?.status === "CHECKED_IN" || booking?.status === "IN_PLAY",
    isCheckedOut: booking?.status === "CHECKED_OUT",
  };
}

function isUpcomingBooking(booking) {
  const status = booking?.status;
  return ["PENDING", "CONFIRMED", "CHECKED_IN", "IN_PLAY"].includes(status);
}

function isCompletedBooking(booking) {
  const status = booking?.status;
  return ["COMPLETED", "CHECKED_OUT"].includes(status);
}

function isCancelledBooking(booking) {
  const status = booking?.status;
  return ["CANCELLED", "REJECTED"].includes(status);
}

function buildCourtInfo(booking) {
  return {
    id: booking?.courtId || booking?.venueId || null,
    name: booking?.venueName || booking?.courtName || "Court Booking",
    address:
      booking?.venueAddress ||
      booking?.courtAddress ||
      booking?.address ||
      "Address not available",
  };
}

function buildCustomerInfo(booking) {
  return {
    fullName:
      booking?.customerName ||
      booking?.bookedByName ||
      booking?.fullName ||
      "",
    phone:
      booking?.customerPhone ||
      booking?.phone ||
      booking?.phoneNumber ||
      "",
    email: booking?.customerEmail || booking?.email || "",
  };
}

function buildDepositPaymentIntent(booking) {
  const actionState = getActionState(booking);
  const amount = Number(actionState.depositRequiredAmount || 0);

  return {
    type: "BOOKING_ITEM_PAYMENT",
    bookingItemId: actionState.bookingItemId,
    court: buildCourtInfo(booking),
    items: [
      {
        startTime: booking?.startTime,
        endTime: booking?.endTime,
        note: booking?.note || "50% deposit payment",
        price: amount,
      },
    ],
    totalPrice: amount,
    totalSelectedCount: 1,
    bookingForm: {
      isGuest: false,
      note: booking?.note || "",
    },
    customer: buildCustomerInfo(booking),
    returnTo: "/my-bookings",
  };
}

function buildSharePaymentIntent(booking) {
  const shareAmount = Number(
    booking?.shareAmount ?? booking?.participationShareAmount ?? 0
  );

  return {
    type: "PARTICIPATION_SHARE",
    participationId: booking?.participationId || null,
    court: buildCourtInfo(booking),
    items: [
      {
        startTime: booking?.startTime,
        endTime: booking?.endTime,
        note: booking?.note || "Share payment",
        price: shareAmount,
      },
    ],
    totalPrice: shareAmount,
    totalSelectedCount: 1,
    bookingForm: {
      isGuest: false,
      note: booking?.note || "",
    },
    customer: buildCustomerInfo(booking),
    returnTo: "/my-bookings",
  };
}

function InfoItem({ icon, label, value }) {
  return (
    <div className="flex items-start gap-3">
      <div className="mt-0.5 text-slate-400">{icon}</div>
      <div>
        <p className="text-sm text-slate-400">{label}</p>
        <p className="text-base font-medium text-slate-800">{value}</p>
      </div>
    </div>
  );
}

function MissingItemWarning() {
  return (
    <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
      <div className="flex items-start gap-2">
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
        <div>
          This booking is missing <span className="font-semibold">bookingItemId</span>,
          so session actions such as payment, QR, cancel, and manage are temporarily unavailable.
        </div>
      </div>
    </div>
  );
}

function BookingCard({
  booking,
  currentUserId,
  onCancel,
  onOpenQr,
  onPayDeposit,
  onPayShare,
  onRespondInvite,
  onSelfCancel,
  inviteActionKey,
}) {
  const status = statusMap[booking.status] || statusMap.PENDING;
  const paymentStatus =
    paymentStatusMap[booking.paymentStatus] || paymentStatusMap.UNPAID;
  const actionState = getActionState(booking);
  const itemId = actionState.bookingItemId;
  const participationId = booking?.participationId || null;
  const isAcceptingInvite = inviteActionKey === `accept-${participationId}`;
  const isRejectingInvite = inviteActionKey === `reject-${participationId}`;
  const isCancellingParticipation =
    inviteActionKey === `cancel-${participationId}`;
  const selfCancelLabel =
    booking?.participationSource === "HOST_INVITED"
      ? "Cancel Participation"
      : "Cancel Request";
  const canShowReviewForm =
    actionState.hasItemContext &&
    ["CHECKED_OUT", "COMPLETED"].includes(String(booking?.status || "").toUpperCase());

  return (
    <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <h2 className="text-xl font-semibold text-slate-900">
              {booking.venueName || booking.courtName || "Venue"}
            </h2>

            <span
              className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${status.badgeClass}`}
            >
              Booking: {status.label}
            </span>

            <span
              className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${paymentStatus.className}`}
            >
              Payment: {paymentStatus.label}
            </span>

            {booking.isRepresentative ? (
              <span className="inline-flex rounded-full bg-blue-100 px-2.5 py-1 text-xs font-medium text-blue-700 ring-1 ring-inset ring-blue-200">
                Representative
              </span>
            ) : null}

            {booking.playerCountLocked ? (
              <span className="inline-flex rounded-full bg-indigo-100 px-2.5 py-1 text-xs font-medium text-indigo-700 ring-1 ring-inset ring-indigo-200">
                Count Locked
              </span>
            ) : null}
          </div>

          <p className="mt-2 text-sm text-slate-500">
            Booking ID: {getBookingDisplayCode(booking)}
          </p>

          {itemId ? (
            <p className="mt-1 text-xs text-slate-400">Session Item: {itemId}</p>
          ) : null}
        </div>
      </div>

      <div className="mt-5 grid gap-4 border-b border-slate-200 pb-5 sm:grid-cols-3 sm:gap-6">
        <InfoItem
          icon={<CalendarDays className="h-4 w-4" />}
          label="Date"
          value={formatDate(booking.startTime)}
        />
        <InfoItem
          icon={<Clock3 className="h-4 w-4" />}
          label="Time"
          value={formatTimeRange(booking.startTime, booking.endTime)}
        />
        <InfoItem
          icon={<MapPin className="h-4 w-4" />}
          label="Total Price"
          value={formatPrice(
            booking.totalPrice ?? booking.price ?? booking.finalAmount
          )}
        />
      </div>

      {actionState.isAwaitingApproval && (
        <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          This booking is waiting for owner approval. Deposit payment will be
          available after confirmation.
        </div>
      )}

      {actionState.canPayDeposit && (
        <div className="mt-4 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-800">
          This booking requires a 50% deposit from the representative.
          <div className="mt-1 font-semibold">
            Deposit amount: {formatPrice(actionState.depositRequiredAmount)}
          </div>
          {booking.depositExpiredAt ? (
            <div className="mt-1 text-blue-700">
              Payment deadline: {formatDateTime(booking.depositExpiredAt)}
            </div>
          ) : null}
        </div>
      )}

      {booking.participationStatus && (
        <div className="mt-4 rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700">
          <div className="flex flex-wrap items-center gap-2">
            <span className="font-semibold">Your participation:</span>
            <span>{booking.participationStatus}</span>
            {booking.participationSource ? (
              <span>- {booking.participationSource.replaceAll("_", " ")}</span>
            ) : null}
            {booking.participationPaymentStatus ? (
              <span>- Share {booking.participationPaymentStatus}</span>
            ) : null}
          </div>
          {booking.canAcceptInvite ? (
            <div className="mt-1 text-slate-600">
              This host invitation is waiting for your response.
            </div>
          ) : null}
          {booking.participationSource === "PUBLIC_JOIN" &&
          booking.participationStatus === "PENDING" ? (
            <div className="mt-1 text-slate-600">
              Your join request is pending host review.
            </div>
          ) : null}
          {booking.canPayShare ? (
            <div className="mt-1 text-slate-600">
              Complete your share payment to stay eligible for check-in.
            </div>
          ) : null}
        </div>
      )}

      {actionState.canShowQr && (
        <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          Required payments are complete. Show this QR code to the staff for
          check-in.
        </div>
      )}

      {actionState.isPlaying && (
        <div className="mt-4 rounded-xl border border-sky-200 bg-sky-50 px-4 py-3 text-sm text-sky-800">
          This booking is currently in progress.
        </div>
      )}

      {actionState.isCheckedOut && (
        <div className="mt-4 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3 text-sm text-violet-800">
          This session has been checked out. Final settlement or refund will be
          processed after play.
        </div>
      )}

      {canShowReviewForm ? (
        <div className="mt-5">
          <BookingReviewForm
            bookingId={booking.bookingItemId}
            courtId={booking.courtId || booking.venueId}
            courtName={booking.venueName || booking.courtName}
            session={{
              courtName: booking.venueName || booking.courtName || "Court Booking",
              startTime: booking.startTime,
              endTime: booking.endTime,
              locationName: booking.venueAddress || booking.courtAddress || booking.address,
            }}
            eligible={Boolean(currentUserId)}
            isCheckoutComplete
          />
        </div>
      ) : null}

      {!actionState.hasItemContext && <MissingItemWarning />}

      <div className="mt-4 flex flex-wrap items-center gap-3">
        {actionState.canPayDeposit && (
          <button
            type="button"
            onClick={() => onPayDeposit(booking)}
            className="inline-flex items-center justify-center rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-blue-700"
          >
            <CreditCard className="mr-2 h-4 w-4" />
            Pay 50% Deposit
          </button>
        )}

        {actionState.canShowQr && (
          <button
            type="button"
            onClick={() => onOpenQr(booking)}
            className="inline-flex items-center justify-center rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-emerald-700"
          >
            <QrCode className="mr-2 h-4 w-4" />
            Show Check-in QR
          </button>
        )}

        {actionState.canPayShare && (
          <button
            type="button"
            onClick={() => onPayShare(booking)}
            className="inline-flex items-center justify-center rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-blue-700"
          >
            <CreditCard className="mr-2 h-4 w-4" />
            Pay Share Amount
          </button>
        )}

        {actionState.canAcceptInvite && (
          <button
            type="button"
            onClick={() => onRespondInvite(booking, "ACCEPT")}
            disabled={isAcceptingInvite}
            className="inline-flex items-center justify-center rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isAcceptingInvite ? "Accepting..." : "Accept Invitation"}
          </button>
        )}

        {actionState.canSelfReject && (
          <button
            type="button"
            onClick={() => onRespondInvite(booking, "DECLINE")}
            disabled={isRejectingInvite}
            className="inline-flex items-center justify-center rounded-xl border border-rose-200 bg-white px-4 py-2.5 text-sm font-medium text-rose-600 transition hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isRejectingInvite ? "Rejecting..." : "Reject Invitation"}
          </button>
        )}

        {actionState.canSelfCancel && (
          <button
            type="button"
            onClick={() => onSelfCancel(booking)}
            disabled={isCancellingParticipation}
            className="inline-flex items-center justify-center rounded-xl border border-rose-200 bg-white px-4 py-2.5 text-sm font-medium text-rose-600 transition hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isCancellingParticipation ? "Cancelling..." : selfCancelLabel}
          </button>
        )}

        {actionState.canViewSession && itemId && (
          <Link
            to={actionState.sessionUrl}
            className="inline-flex items-center justify-center rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
          >
            <Users className="mr-2 h-4 w-4" />
            {actionState.canManage ? "Manage Session" : "View Session"}
          </Link>
        )}

        {actionState.canCancel && (
          <button
            type="button"
            onClick={() => onCancel(booking)}
            aria-label={`Cancel booking ${itemId}`}
            className="inline-flex h-11 w-11 items-center justify-center rounded-xl border border-red-200 text-red-500 transition hover:bg-red-50"
          >
            <X className="h-4 w-4" />
          </button>
        )}

        {booking.courtId ? (
          <Link
            to={`/courts/${booking.courtId}`}
            className="inline-flex items-center justify-center rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
          >
            <RefreshCcw className="mr-2 h-4 w-4" />
            Book Again
          </Link>
        ) : null}
      </div>

      {!!(
        booking.participantCount ||
        booking.targetPlayerCount ||
        booking.maxParticipants
      ) && (
        <div className="mt-4 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700">
          <div className="flex items-center gap-2">
            <Users className="h-4 w-4" />
            <span>
              {booking.participantCount || 0} /{" "}
              {booking.targetPlayerCount || booking.maxParticipants || "-"} players
              joined
            </span>
          </div>

          {booking.shareAmount ? (
            <div className="mt-1 text-blue-700">
              Share amount: {formatPrice(booking.shareAmount)}
            </div>
          ) : null}
        </div>
      )}
    </article>
  );
}

function TabButton({ tab, active, onClick }) {
  return (
    <button
      type="button"
      onClick={() => onClick(tab.key)}
      className={`rounded-xl border px-4 py-2 text-sm font-medium transition ${
        active
          ? "border-blue-600 bg-blue-600 text-white"
          : "border-slate-300 bg-white text-slate-700 hover:bg-slate-50"
      }`}
    >
      {tab.label}
    </button>
  );
}

export default function MyBookingsPage() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState("ALL");
  const [allItems, setAllItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [inviteActionKey, setInviteActionKey] = useState("");

  const [qrModalOpen, setQrModalOpen] = useState(false);
  const [selectedBooking, setSelectedBooking] = useState(null);
  const [qrData, setQrData] = useState(null);
  const [qrLoading, setQrLoading] = useState(false);

  const currentUserId = getCurrentUserId();

  const loadData = useCallback(
    async ({ silent = false } = {}) => {
      if (silent) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }

      setError("");

      try {
        if (!currentUserId) {
          setAllItems([]);
          setError("User session not found. Please sign in again.");
          return;
        }

        const res = await getMyBookings("ALL");

        if (res.success) {
          const data = Array.isArray(res.data) ? res.data : [];
          setAllItems(data);
        } else {
          setAllItems([]);
          setError(res.message || "Unable to load bookings.");
        }
      } catch (err) {
        setAllItems([]);
        setError(
          err?.message || "An unexpected error occurred while loading bookings."
        );
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [currentUserId]
  );

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCancel = useCallback(
    async (booking) => {
      try {
        const itemId = getBookingItemId(booking);
        if (!itemId) {
          throw new Error("Booking item not found.");
        }

        const confirmed = window.confirm(
          "Are you sure you want to cancel this booking?"
        );
        if (!confirmed) return;

        const res = await cancelBookingItem(
          itemId,
          currentUserId,
          "Cancelled by user"
        );

        if (res.success) {
          await loadData({ silent: true });
        } else {
          alert(res.message || "Unable to cancel this booking.");
        }
      } catch (err) {
        alert(err.message || "Unable to cancel this booking.");
      }
    },
    [currentUserId, loadData]
  );

  const handlePayDeposit = useCallback(
    (booking) => {
      const itemId = getBookingItemId(booking);

      if (!itemId) {
        alert("Booking item not found.");
        return;
      }

      navigate("/confirm-booking", {
        state: {
          paymentIntent: buildDepositPaymentIntent(booking),
        },
      });
    },
    [navigate]
  );

  const handlePayShare = useCallback(
    (booking) => {
      if (!booking?.participationId) {
        alert("Participation not found.");
        return;
      }

      navigate("/confirm-booking", {
        state: {
          paymentIntent: buildSharePaymentIntent(booking),
        },
      });
    },
    [navigate]
  );

  const handleRespondInvite = useCallback(
    async (booking, action) => {
      try {
        if (!booking?.participationId) {
          throw new Error("Invitation not found.");
        }

        setInviteActionKey(
          `${action === "ACCEPT" ? "accept" : "reject"}-${booking.participationId}`
        );

        const res = await respondBookingInvite(booking.participationId, action);
        if (!res?.success) {
          throw new Error(res?.message || "Unable to respond to invitation.");
        }

        await loadData({ silent: true });
      } catch (error) {
        alert(error.message || "Unable to respond to invitation.");
      } finally {
        setInviteActionKey("");
      }
    },
    [loadData]
  );

  const handleSelfCancelParticipation = useCallback(
    async (booking) => {
      try {
        if (!booking?.participationId) {
          throw new Error("Participation not found.");
        }

        setInviteActionKey(`cancel-${booking.participationId}`);

        const res = await selfCancelBookingParticipation(
          booking.participationId,
          booking?.participationSource === "HOST_INVITED"
            ? "Cancelled by participant"
            : "Cancelled request by participant"
        );

        if (!res?.success) {
          throw new Error(res?.message || "Unable to cancel participation.");
        }

        await loadData({ silent: true });
      } catch (error) {
        alert(error.message || "Unable to cancel participation.");
      } finally {
        setInviteActionKey("");
      }
    },
    [loadData]
  );

  const handleOpenQr = useCallback(async (booking) => {
    try {
      const itemId = getBookingItemId(booking);
      if (!itemId) {
        throw new Error("Booking item not found.");
      }

      setSelectedBooking(booking);
      setQrModalOpen(true);
      setQrLoading(true);
      setQrData(null);

      const res = await getBookingCheckinQr({
        bookingItemId: itemId,
      });

      if (!res?.success) {
        throw new Error(res?.message || "Unable to load the QR code.");
      }

      setQrData(res.data);
    } catch (error) {
      alert(error.message || "Unable to load the QR code.");
      setQrModalOpen(false);
      setSelectedBooking(null);
      setQrData(null);
    } finally {
      setQrLoading(false);
    }
  }, []);

  const handleCloseQr = useCallback(() => {
    setQrModalOpen(false);
    setSelectedBooking(null);
    setQrData(null);
  }, []);

  const filteredItems = useMemo(() => {
    if (activeTab === "ALL") return allItems;
    if (activeTab === "CONFIRMED") {
      return allItems.filter(isUpcomingBooking);
    }
    if (activeTab === "COMPLETED") {
      return allItems.filter(isCompletedBooking);
    }
    if (activeTab === "CANCELLED") {
      return allItems.filter(isCancelledBooking);
    }
    return allItems;
  }, [allItems, activeTab]);

  const emptyText = useMemo(() => {
    if (loading) return "Loading bookings...";
    if (activeTab === "CONFIRMED") return "No upcoming bookings found.";
    if (activeTab === "COMPLETED") return "No completed bookings found.";
    if (activeTab === "CANCELLED") return "No cancelled bookings found.";
    return "No bookings found.";
  }, [loading, activeTab]);

  const stats = useMemo(() => {
    const total = filteredItems.length;
    const manageable = filteredItems.filter(
      (item) => Boolean(item?.bookingItemId && item?.canManage)
    ).length;
    const missingItemId = filteredItems.filter(
      (item) => !item?.bookingItemId
    ).length;

    return { total, manageable, missingItemId };
  }, [filteredItems]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <CourtHeader />

      <main className="mx-auto w-full max-w-7xl px-4 py-8 sm:px-6 lg:px-8 lg:py-10">
        <section className="rounded-3xl bg-white/70 p-4 sm:p-6 lg:p-8">
          <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
            <div>
              <h1 className="text-3xl font-bold tracking-tight text-slate-900">
                My Bookings
              </h1>
              <p className="mt-2 text-base text-slate-500">
                View and manage your badminton court bookings.
              </p>
            </div>

            <button
              type="button"
              onClick={() => loadData({ silent: true })}
              disabled={refreshing}
              className="inline-flex items-center justify-center rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <RefreshCcw
                className={`mr-2 h-4 w-4 ${refreshing ? "animate-spin" : ""}`}
              />
              {refreshing ? "Refreshing..." : "Refresh"}
            </button>
          </div>

          <div className="mt-6 grid gap-3 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white px-4 py-4">
              <p className="text-sm text-slate-500">Loaded Bookings</p>
              <p className="mt-1 text-2xl font-semibold text-slate-900">
                {stats.total}
              </p>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white px-4 py-4">
              <p className="text-sm text-slate-500">Manageable Sessions</p>
              <p className="mt-1 text-2xl font-semibold text-slate-900">
                {stats.manageable}
              </p>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white px-4 py-4">
              <p className="text-sm text-slate-500">Missing bookingItemId</p>
              <p className="mt-1 text-2xl font-semibold text-slate-900">
                {stats.missingItemId}
              </p>
            </div>
          </div>

          <div className="mt-6 flex flex-wrap gap-3">
            {bookingTabs.map((tab) => (
              <TabButton
                key={tab.key}
                tab={tab}
                active={activeTab === tab.key}
                onClick={setActiveTab}
              />
            ))}
          </div>

          {error && (
            <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {error}
            </div>
          )}

          {stats.missingItemId > 0 && !error && (
            <div className="mt-6 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
              Some bookings are missing <span className="font-semibold">bookingItemId</span>.
              Session actions will remain disabled for those records until the backend list API returns item-level data.
            </div>
          )}

          <div className="mt-8 space-y-4">
            {filteredItems.length > 0 ? (
              filteredItems.map((booking, index) => {
                const key =
                  booking.bookingItemId ||
                  booking.bookingOrderId ||
                  booking.bookingCode ||
                  `${booking.startTime || "booking"}-${index}`;

                return (
                  <BookingCard
                    key={key}
                    booking={booking}
                    currentUserId={currentUserId}
                    onCancel={handleCancel}
                    onOpenQr={handleOpenQr}
                    onPayDeposit={handlePayDeposit}
                    onPayShare={handlePayShare}
                    onRespondInvite={handleRespondInvite}
                    onSelfCancel={handleSelfCancelParticipation}
                    inviteActionKey={inviteActionKey}
                  />
                );
              })
            ) : (
              <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
                {emptyText}
              </div>
            )}
          </div>
        </section>
      </main>

      <CourtFooter />

      <BookingQrModal
        open={qrModalOpen}
        booking={selectedBooking}
        qrData={qrData}
        loading={qrLoading}
        onClose={handleCloseQr}
      />
    </div>
  );
}
