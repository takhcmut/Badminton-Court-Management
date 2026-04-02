import { http } from "../../../shared/api/http";
import {
  extractError,
  extractErrorMessage,
  unwrapDetails,
} from "../../../shared/utils/courtApiHelper";

function toIsoStringSafe(value) {
  if (!value) return null;
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return null;
  return d.toISOString();
}

/**
 * GET /api/booking-items/courts/{courtId}?status&from&to
 */
export async function getCourtBookingItems({ courtId, status, from, to }) {
  try {
    const params = {};

    if (status) params.status = status;
    if (from) params.from = from;
    if (to) params.to = to;

    const res = await http.get(`/api/booking-items/courts/${courtId}`, {
      params,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code,
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

/**
 * GET /api/booking-items/users/{userId}?status=
 */
export async function getMyBookings(status = "ALL") {
  try {
    const res = await http.get(`/api/booking-orders/me`, {
      params: { status },
    });

    const details = unwrapDetails(res?.data);
    const items = Array.isArray(details) ? details : details?.items || [];

    return {
      success: true,
      data: items,
      message: res?.data?.message || res?.data?.code || "MY_BOOKINGS_FETCHED",
    };
  } catch (err) {
    return {
      success: false,
      data: [],
      message: extractErrorMessage(err),
    };
  }
}

/**
 * POST /api/booking-items/{bookingItemId}/cancel
 * params = { cancelledBy, reason? }
 */
export async function cancelBookingItem(bookingItemId, cancelledBy, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/${bookingItemId}/cancel`,
      null,
      {
        params: { cancelledBy, reason },
      }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_CANCELLED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * POST /api/payments/deposit/create
 * payload = { bookingItemId, userId }
 */
export async function createDepositPaymentUrl(payload) {
  try {
    const res = await http.post("/api/payments/deposit/create", payload);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "DEPOSIT_PAYMENT_URL_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * POST /api/booking/checkin-qr
 */
export async function getBookingCheckinQr(payload) {
  try {
    const res = await http.post("/api/booking/checkin-qr", payload);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "CHECKIN_QR_FETCHED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * PATCH /api/booking-items/{bookingItemId}/status
 * payload = { action, actorUserId, reason? }
 */
export async function updateBookingItemStatus(bookingItemId, payload) {
  try {
    const res = await http.patch(
      `/api/booking-items/${bookingItemId}/status`,
      payload
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code,
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * POST /api/staff/bookings/{bookingItemId}/checkin-qr?actorUserId=
 */
export async function generateCheckinQr(bookingItemId, actorUserId) {
  try {
    const params = {};
    if (actorUserId) params.actorUserId = actorUserId;

    const res = await http.post(
      `/api/staff/bookings/${bookingItemId}/checkin-qr`,
      null,
      { params }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "QR_GENERATED",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

/**
 * POST /api/staff/bookings/checkin/scan
 * payload = { token, bookingItemId }
 */
export async function scanCheckinQr(token, bookingItemId) {
  try {
    const res = await http.post(`/api/staff/bookings/checkin/scan`, {
      token,
      bookingItemId,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "CHECKIN_SUCCESS",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

/**
 * POST /api/staff/bookings/{bookingItemId}/checkout-payment
 */
export async function createCheckoutPayment(bookingItemId) {
  try {
    const res = await http.post(
      `/api/staff/bookings/${bookingItemId}/checkout-payment`
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "CHECKOUT_PAYMENT_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

/**
 * GET /api/payments/vnpay/return
 */
export async function handleVnpayReturn(params) {
  try {
    const res = await http.get("/api/payments/vnpay/return", { params });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "VNPAY_RETURN_HANDLED",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

/**
 * POST /api/staff/bookings/{bookingItemId}/checkout-settlement
 * payload = { finalAmount }
 */
export async function settleCheckoutPayment(bookingItemId, payload) {
  try {
    const res = await http.post(
      `/api/staff/bookings/${bookingItemId}/checkout-settlement`,
      payload
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "CHECKOUT_SETTLEMENT_DONE",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

export function mergeContinuousBookingItems(items = []) {
  const sorted = [...items]
    .filter((x) => x?.startTime && x?.endTime)
    .sort(
      (a, b) =>
        new Date(a.startTime).getTime() - new Date(b.startTime).getTime()
    );

  if (!sorted.length) return [];

  const merged = [];
  let current = {
    startTime: toIsoStringSafe(sorted[0].startTime),
    endTime: toIsoStringSafe(sorted[0].endTime),
    price: Number(sorted[0].price || 0),
  };

  for (let i = 1; i < sorted.length; i += 1) {
    const next = sorted[i];
    const nextStart = toIsoStringSafe(next.startTime);
    const nextEnd = toIsoStringSafe(next.endTime);

    const currentEndMs = new Date(current.endTime).getTime();
    const nextStartMs = new Date(nextStart).getTime();

    if (currentEndMs === nextStartMs) {
      current.endTime = nextEnd;
      current.price = Number(current.price || 0) + Number(next.price || 0);
      continue;
    }

    merged.push(current);
    current = {
      startTime: nextStart,
      endTime: nextEnd,
      price: Number(next.price || 0),
    };
  }

  merged.push(current);
  return merged;
}

/**
 * POST /api/bookings
 */
export async function createCourtBooking(payload) {
  try {
    const res = await http.post("/api/bookings", payload);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_CREATED",
      code: res?.data?.code || null,
    };
  } catch (err) {
    const error = extractError(err);

    return {
      success: false,
      message: error.message,
      code: error.code,
      details: error.details,
      status: error.status,
    };
  }
}

/**
 * GET /api/booking-items/{bookingItemId}/session
 */
export async function getBookingSessionDetails(bookingItemId) {
  try {
    const res = await http.get(`/api/booking-items/${bookingItemId}/session`);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_SESSION_FETCHED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

export async function getFindPlayerSessions(params = {}) {
  try {
    const res = await http.get("/api/booking-items/find-player", { params });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "FIND_PLAYER_SESSIONS_FETCHED",
    };
  } catch (err) {
    return {
      success: false,
      data: { items: [], total: 0, page: 1, size: 12 },
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function publishBookingSession(bookingItemId) {
  try {
    const res = await http.post(`/api/booking-items/${bookingItemId}/publish`);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_SESSION_PUBLISHED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function unpublishBookingSession(bookingItemId) {
  try {
    const res = await http.post(`/api/booking-items/${bookingItemId}/unpublish`);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_SESSION_UNPUBLISHED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

/**
 * PATCH /api/booking-items/{bookingItemId}/player-config
 * payload = { actorUserId, targetPlayerCount, lockPlayerCount }
 */
export async function updateBookingItemPlayerConfig(bookingItemId, payload) {
  try {
    const res = await http.patch(
      `/api/booking-items/${bookingItemId}/player-config`,
      {
        targetPlayerCount: payload.targetPlayerCount,
        lockPlayerCount: payload.lockPlayerCount,
      }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PLAYER_CONFIG_UPDATED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * POST /api/booking-items/{bookingItemId}/invites
 * payload = { invitedUserId, message? }
 */
export async function createBookingInvite(bookingItemId, payload) {
  try {
    const res = await http.post(
      `/api/booking-items/${bookingItemId}/invites`,
      payload
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_INVITE_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

export async function createPublicJoinRequest(bookingItemId, payload = {}) {
  try {
    const res = await http.post(
      `/api/booking-items/${bookingItemId}/join-requests`,
      payload
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_JOIN_REQUEST_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

/**
 * POST /api/booking-items/invites/{inviteId}/cancel
 * payload = { reason? }
 */
export async function cancelBookingInvite(inviteId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/invites/${inviteId}/cancel`,
      { reason }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || res?.data?.code || "BOOKING_INVITE_CANCELLED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}

export async function respondBookingInvite(inviteId, action) {
  try {
    const res = await http.post(
      `/api/booking-items/invites/${inviteId}/respond`,
      { action }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_INVITE_RESPONDED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function confirmBookingParticipation(participationId) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/confirm`
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PARTICIPATION_CONFIRMED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function rejectBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/reject`,
      { reason }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PARTICIPATION_REJECTED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function cancelBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/cancel`,
      { reason }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PARTICIPATION_CANCELLED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function selfRejectBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/self-reject`,
      { reason }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PARTICIPATION_SELF_REJECTED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function selfCancelBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/self-cancel`,
      { reason }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "BOOKING_PARTICIPATION_SELF_CANCELLED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function createParticipationSharePaymentUrl(participationId) {
  try {
    const res = await http.post(
      `/api/payments/participations/${participationId}/share/create`
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message:
        res?.data?.message || res?.data?.code || "PARTICIPATION_SHARE_PAYMENT_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
      code: extractError(err).code,
      details: extractError(err).details,
      status: extractError(err).status,
    };
  }
}

export async function searchUsers(keyword) {
  try {
    const res = await http.get("/api/users/search", {
      params: { keyword },
    });

    const details = unwrapDetails(res?.data);
    const items = Array.isArray(details) ? details : details?.items || [];

    return {
      success: true,
      data: items,
      message: res?.data?.message || res?.data?.code || "USERS_SEARCHED",
    };
  } catch (err) {
    return {
      success: false,
      data: [],
      message: extractErrorMessage(err),
    };
  }
}
