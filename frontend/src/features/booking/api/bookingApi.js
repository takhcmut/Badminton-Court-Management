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

function buildSuccess(res, fallbackMessage, transform) {
  const details = unwrapDetails(res?.data);
  return {
    success: true,
    data: typeof transform === "function" ? transform(details) : details,
    message: res?.data?.message || res?.data?.code || fallbackMessage,
    code: res?.data?.code || null,
  };
}

function buildFailure(err, fallbackData = null) {
  const error = extractError(err);
  return {
    success: false,
    data: fallbackData,
    message: error.message || extractErrorMessage(err),
    code: error.code || null,
    details: error.details,
    status: error.status,
  };
}

function normalizeQueryParams(params) {
  if (!params) return {};
  if (params instanceof URLSearchParams) {
    return Object.fromEntries(params.entries());
  }
  return params;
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

    return buildSuccess(res, "COURT_BOOKING_ITEMS_FETCHED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * GET /api/booking-orders/me?status=
 */
export async function getMyBookings(status = "ALL") {
  try {
    const res = await http.get(`/api/booking-orders/me`, {
      params: { status },
    });

    return buildSuccess(res, "MY_BOOKINGS_FETCHED", (details) =>
      Array.isArray(details) ? details : details?.items || []
    );
  } catch (err) {
    return buildFailure(err, []);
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

    return buildSuccess(res, "BOOKING_CANCELLED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * POST /api/payments/deposit/create
 * payload = { bookingItemId }
 */
export async function createDepositPayment(payloadOrBookingItemId) {
  try {
    const payload =
      typeof payloadOrBookingItemId === "object" &&
      payloadOrBookingItemId !== null
        ? { bookingItemId: payloadOrBookingItemId.bookingItemId }
        : { bookingItemId: payloadOrBookingItemId };

    const res = await http.post("/api/payments/deposit/create", payload);

    return buildSuccess(res, "DEPOSIT_PAYMENT_URL_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * Backward-compatible alias
 */
export const createDepositPaymentUrl = createDepositPayment;

/**
 * POST /api/booking/checkin-qr
 */
export async function getBookingCheckinQr(payload) {
  try {
    const res = await http.post("/api/booking/checkin-qr", payload);

    return buildSuccess(res, "CHECKIN_QR_FETCHED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "BOOKING_ITEM_STATUS_UPDATED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "QR_GENERATED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "CHECKIN_SUCCESS");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "CHECKOUT_PAYMENT_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * GET /api/payments/vnpay/return
 */
export async function handleVnpayReturn(params) {
  try {
    const res = await http.get("/api/payments/vnpay/return", {
      params: normalizeQueryParams(params),
    });

    return buildSuccess(res, "VNPAY_RETURN_HANDLED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "CHECKOUT_SETTLEMENT_DONE");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "BOOKING_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * POST /api/bookings/quote
 */
export async function quoteCourtBooking(payload) {
  try {
    const res = await http.post("/api/bookings/quote", payload);

    return buildSuccess(res, "BOOKING_QUOTED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * GET /api/booking-items/{bookingItemId}/session
 */
export async function getBookingSessionDetails(bookingItemId) {
  try {
    const res = await http.get(`/api/booking-items/${bookingItemId}/session`);

    return buildSuccess(res, "BOOKING_SESSION_FETCHED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function getFindPlayerSessions(params = {}) {
  try {
    const res = await http.get("/api/booking-items/find-player", { params });

    return buildSuccess(res, "FIND_PLAYER_SESSIONS_FETCHED");
  } catch (err) {
    return buildFailure(err, { items: [], total: 0, page: 1, size: 12 });
  }
}

export async function publishBookingSession(bookingItemId) {
  try {
    const res = await http.post(`/api/booking-items/${bookingItemId}/publish`);

    return buildSuccess(res, "BOOKING_SESSION_PUBLISHED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function unpublishBookingSession(bookingItemId) {
  try {
    const res = await http.post(`/api/booking-items/${bookingItemId}/unpublish`);

    return buildSuccess(res, "BOOKING_SESSION_UNPUBLISHED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * PATCH /api/booking-items/{bookingItemId}/player-config
 * payload = { targetPlayerCount, lockPlayerCount }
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

    return buildSuccess(res, "BOOKING_PLAYER_CONFIG_UPDATED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "BOOKING_INVITE_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function createPublicJoinRequest(bookingItemId, payload = {}) {
  try {
    const res = await http.post(
      `/api/booking-items/${bookingItemId}/join-requests`,
      payload
    );

    return buildSuccess(res, "BOOKING_JOIN_REQUEST_CREATED");
  } catch (err) {
    return buildFailure(err, null);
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

    return buildSuccess(res, "BOOKING_INVITE_CANCELLED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function respondBookingInvite(inviteId, action) {
  try {
    const res = await http.post(
      `/api/booking-items/invites/${inviteId}/respond`,
      { action }
    );

    return buildSuccess(res, "BOOKING_INVITE_RESPONDED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function confirmBookingParticipation(participationId) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/confirm`
    );

    return buildSuccess(res, "BOOKING_PARTICIPATION_CONFIRMED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function rejectBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/reject`,
      { reason }
    );

    return buildSuccess(res, "BOOKING_PARTICIPATION_REJECTED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function cancelBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/cancel`,
      { reason }
    );

    return buildSuccess(res, "BOOKING_PARTICIPATION_CANCELLED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function selfRejectBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/self-reject`,
      { reason }
    );

    return buildSuccess(res, "BOOKING_PARTICIPATION_SELF_REJECTED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function selfCancelBookingParticipation(participationId, reason) {
  try {
    const res = await http.post(
      `/api/booking-items/participations/${participationId}/self-cancel`,
      { reason }
    );

    return buildSuccess(res, "BOOKING_PARTICIPATION_SELF_CANCELLED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * POST /api/payments/participations/{participationId}/share/create
 */
export async function createParticipationSharePayment(participationId) {
  try {
    const res = await http.post(
      `/api/payments/participations/${participationId}/share/create`
    );

    return buildSuccess(res, "PARTICIPATION_SHARE_PAYMENT_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

/**
 * Backward-compatible alias
 */
export const createParticipationSharePaymentUrl =
  createParticipationSharePayment;

export async function searchUsers(keyword) {
  try {
    const res = await http.get("/api/users/search", {
      params: { keyword },
    });

    return buildSuccess(res, "USERS_SEARCHED", (details) =>
      Array.isArray(details) ? details : details?.items || []
    );
  } catch (err) {
    return buildFailure(err, []);
  }
}
