import { http } from "../../../shared/api/http";
import { extractErrorMessage, extractFieldErrors, unwrapDetails } from "../../../shared/utils/courtApiHelper";

function ok(data) {
  return { success: true, data };
}

function fail(err, fallback) {
  return {
    success: false,
    message: extractErrorMessage(err),
    fieldErrors: extractFieldErrors(err),
    data: fallback,
  };
}

export async function getEvents(tab = "discover", keyword = "") {
  try {
    const res = await http.get("/api/events", {
      params: { tab, keyword: keyword || undefined },
    });
    const details = unwrapDetails(res?.data) || {};
    return ok(Array.isArray(details.items) ? details.items : []);
  } catch (err) {
    return fail(err, []);
  }
}

export async function getEventDetail(eventId) {
  try {
    const res = await http.get(`/api/events/${eventId}`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function createEvent(payload) {
  try {
    const res = await http.post("/api/events", payload);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function updateEvent(eventId, payload) {
  try {
    const res = await http.put(`/api/events/${eventId}`, payload);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function cancelEvent(eventId) {
  try {
    const res = await http.patch(`/api/events/${eventId}/cancel`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function joinEvent(eventId) {
  try {
    const res = await http.post(`/api/events/${eventId}/join`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function cancelRegistration(eventId) {
  try {
    const res = await http.post(`/api/events/${eventId}/registrations/cancel`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function removeParticipant(eventId, registrationId) {
  try {
    const res = await http.delete(`/api/events/${eventId}/participants/${registrationId}`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function checkInParticipant(eventId, registrationId) {
  try {
    const res = await http.post(`/api/events/${eventId}/participants/${registrationId}/check-in`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}
