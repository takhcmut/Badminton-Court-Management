import { http } from "../../../shared/api/http";

function unwrapDetails(payload) {
  if (!payload) return null;
  return payload.details ?? payload.data ?? payload.result ?? payload;
}

function extractErrorMessage(err) {
  const msg =
    err?.response?.data?.message ||
    err?.response?.data?.error ||
    err?.response?.data?.details ||
    err?.message;

  return typeof msg === "string" ? msg : "Something went wrong";
}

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