import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";
export {
  defaultEventNotificationOptions,
  normalizeOptions,
  normalizeSubscription,
} from "./eventNotificationUtils.js";
import { normalizeOptions, normalizeSubscription } from "./eventNotificationUtils.js";

function ok(res, fallback = null) {
  const payload = res?.data;
  const details = payload && Object.prototype.hasOwnProperty.call(payload, "details")
    ? payload.details
    : unwrapDetails(payload);
  return {
    success: true,
    data: normalizeSubscription(details ?? fallback),
    message: res?.data?.message || res?.data?.code || "",
  };
}

function fail(err, fallback = null) {
  return {
    success: false,
    data: fallback,
    message: extractErrorMessage(err),
    status: err?.response?.status || null,
  };
}

export async function getEventNotificationSubscription(eventId) {
  try {
    const res = await http.get(`/api/events/${eventId}/notification-subscription`);
    return ok(res, null);
  } catch (err) {
    return fail(err, null);
  }
}

export async function subscribeToEventNotifications(eventId, options = {}) {
  if (!eventId) {
    return { success: false, message: "Event is required.", data: null };
  }

  try {
    const res = await http.put(`/api/events/${eventId}/notification-subscription`, normalizeOptions(options));
    return ok(res, null);
  } catch (err) {
    return fail(err, null);
  }
}

export async function unsubscribeFromEventNotifications(eventId) {
  try {
    const res = await http.delete(`/api/events/${eventId}/notification-subscription`);
    return {
      success: true,
      data: normalizeSubscription(unwrapDetails(res?.data)),
      message: "Event notifications removed.",
    };
  } catch (err) {
    return fail(err, null);
  }
}
