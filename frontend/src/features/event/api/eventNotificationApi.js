import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export const defaultEventNotificationOptions = {
  oneDayBefore: true,
  oneHourBefore: true,
  registrationOpens: false,
  eventChanges: true,
  slotAvailable: false,
};

function normalizeOptions(options = {}) {
  return {
    ...defaultEventNotificationOptions,
    ...options,
  };
}

function normalizeSubscription(subscription) {
  if (!subscription) return null;
  return {
    ...subscription,
    subscribed: subscription.subscribed !== false,
    options: normalizeOptions(subscription.options),
  };
}

function ok(res, fallback = null) {
  return {
    success: true,
    data: normalizeSubscription(unwrapDetails(res?.data) ?? fallback),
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
