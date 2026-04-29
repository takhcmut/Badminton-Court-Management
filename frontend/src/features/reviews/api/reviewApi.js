import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";
import { getMyBookings } from "../../booking/api/bookingApi";

const POLL_INTERVAL_MS = 7000;

const QUICK_TAGS = [
  "Clean court",
  "Good lighting",
  "Easy check-in",
  "Friendly staff",
  "Good surface",
  "Crowded",
  "Parking issue",
  "Net issue",
];

const DETAILED_RATING_LABELS = {
  courtQuality: "Court quality",
  lighting: "Lighting",
  cleanliness: "Cleanliness",
  staffService: "Staff service",
  amenities: "Amenities",
  valueForMoney: "Value for money",
};

function ok(res, fallback = null) {
  return {
    success: true,
    data: unwrapDetails(res?.data) ?? fallback,
    message: res?.data?.message || res?.data?.code || "",
    code: res?.data?.code || null,
  };
}

function fail(err, fallback = null) {
  return {
    success: false,
    data: fallback,
    message: extractErrorMessage(err),
    code: err?.response?.data?.code || null,
    status: err?.response?.status || null,
  };
}

function toPayloadRatings(detailedRatings = {}) {
  return Object.entries(detailedRatings).reduce((acc, [key, value]) => {
    const rating = Number(value || 0);
    if (rating > 0) acc[key] = rating;
    return acc;
  }, {});
}

function bookingIdentifier(booking, courtId, userId) {
  return (
    booking?.bookingItemId ||
    booking?.itemId ||
    booking?.id ||
    booking?.bookingOrderId ||
    `court-${courtId}-${userId}`
  );
}

export function getReviewFormOptions() {
  return {
    quickTags: QUICK_TAGS,
    detailedRatingLabels: DETAILED_RATING_LABELS,
  };
}

export async function listCourtReviews(courtId, filters = {}) {
  try {
    const res = await http.get(`/api/courts/${courtId}/reviews`, {
      params: {
        rating: filters.rating || undefined,
        sort: filters.sort || "relevant",
        page: filters.page || 1,
        limit: filters.limit || 10,
      },
    });
    return ok(res, { items: [], total: 0, page: 1, limit: 10, summary: null });
  } catch (err) {
    return fail(err, { items: [], total: 0, page: 1, limit: 10, summary: null });
  }
}

export async function listOwnerReviews(filters = {}) {
  try {
    const res = await http.get("/api/owner/reviews", {
      params: {
        query: filters.query || undefined,
        rating: filters.rating || undefined,
        status: filters.status || "all",
        courtId: filters.courtId || undefined,
      },
    });
    return ok(res, { items: [], summary: null, courts: [] });
  } catch (err) {
    return fail(err, { items: [], summary: null, courts: [] });
  }
}

export async function hasUserReviewedBooking(bookingId) {
  if (!bookingId) return false;

  try {
    const res = await http.get(`/api/bookings/${bookingId}/reviews/eligibility`);
    const details = unwrapDetails(res?.data) || {};
    return Boolean(details.hasReviewed);
  } catch {
    return false;
  }
}

export async function hasUserReviewedCourt(courtId, userId) {
  const booking = await getCompletedBookingForCourt(courtId, userId);
  if (!booking) return false;
  return hasUserReviewedBooking(bookingIdentifier(booking, courtId, userId));
}

export function isCompletedBookingStatus(status) {
  return ["CHECKED_OUT", "COMPLETED"].includes(String(status || "").toUpperCase());
}

export async function getCompletedBookingForCourt(courtId, userId) {
  if (!courtId || !userId) return null;

  const result = await getMyBookings("ALL");
  const items = Array.isArray(result?.data) ? result.data : [];

  return (
    items.find((booking) => {
      const bookingCourtId = booking?.courtId || booking?.venueId;
      const bookingUserId =
        booking?.bookedByUserId ||
        booking?.userId ||
        booking?.customerUserId ||
        userId;

      return (
        String(bookingCourtId) === String(courtId) &&
        String(bookingUserId) === String(userId) &&
        isCompletedBookingStatus(booking?.status)
      );
    }) || null
  );
}

export async function submitBookingReview(payload) {
  const bookingId = payload?.bookingId;
  const rating = Number(payload?.rating || 0);

  if (!bookingId) {
    return { success: false, message: "Completed booking session is required." };
  }

  if (!rating) {
    return { success: false, message: "Overall rating is required." };
  }

  try {
    const res = await http.post(`/api/bookings/${bookingId}/reviews`, {
      rating,
      detailedRatings: toPayloadRatings(payload?.detailedRatings),
      tags: Array.isArray(payload?.tags) ? payload.tags : [],
      comment: String(payload?.comment || "").trim(),
      photoUrls: Array.isArray(payload?.photoUrls) ? payload.photoUrls : [],
    });
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

export async function addReviewReply(reviewId, payload) {
  try {
    const res = await http.post(`/api/reviews/${reviewId}/replies`, {
      message: String(payload?.message || "").trim(),
    });
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

export async function markReviewHelpful(reviewId) {
  try {
    const res = await http.post(`/api/reviews/${reviewId}/helpful`);
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

export async function updateReviewVisibility(reviewId, status) {
  try {
    const res = await http.patch(`/api/owner/reviews/${reviewId}/visibility`, {
      status: status === "hidden" ? "hidden" : "published",
    });
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

export async function toggleReviewPinned(reviewId) {
  try {
    const res = await http.patch(`/api/owner/reviews/${reviewId}/pin`, {});
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

export async function saveOwnerReply(reviewId, message) {
  try {
    const res = await http.post(`/api/owner/reviews/${reviewId}/reply`, {
      message: String(message || "").trim(),
    });
    return ok(res);
  } catch (err) {
    return fail(err, null);
  }
}

function subscribeWithPolling(load, callback) {
  if (typeof window === "undefined") return () => {};

  let active = true;
  let signature = "";

  const run = async () => {
    const result = await load();
    if (!active) return;
    const nextSignature = JSON.stringify(result?.data || result);
    if (nextSignature !== signature) {
      signature = nextSignature;
      callback(result);
    }
  };

  run();
  const intervalId = window.setInterval(run, POLL_INTERVAL_MS);

  return () => {
    active = false;
    window.clearInterval(intervalId);
  };
}

export function subscribeToCourtReviews(courtId, callback, filters = {}) {
  return subscribeWithPolling(
    () => listCourtReviews(courtId, filters),
    callback
  );
}

export function subscribeToReviewReplies(_reviewId, callback) {
  return subscribeWithPolling(async () => ({ success: true, data: [] }), callback);
}
