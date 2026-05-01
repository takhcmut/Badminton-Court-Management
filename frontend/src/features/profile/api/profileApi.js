import { http } from "../../../shared/api/http";
import { extractError, extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

const DEFAULT_PROFILE_PREFERENCES = Object.freeze({
  inAppNotifications: true,
  emailNotifications: true,
  bookingUpdates: true,
  clubUpdates: true,
});

function sanitizePreferences(raw) {
  return {
    inAppNotifications: Boolean(raw?.inAppNotifications ?? DEFAULT_PROFILE_PREFERENCES.inAppNotifications),
    emailNotifications: Boolean(raw?.emailNotifications ?? DEFAULT_PROFILE_PREFERENCES.emailNotifications),
    bookingUpdates: Boolean(raw?.bookingUpdates ?? DEFAULT_PROFILE_PREFERENCES.bookingUpdates),
    clubUpdates: Boolean(raw?.clubUpdates ?? DEFAULT_PROFILE_PREFERENCES.clubUpdates),
  };
}

export async function getCurrentProfile() {
  try {
    const res = await http.get("/api/users/me");
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
      data: null,
    };
  }
}

export function getDefaultProfilePreferences() {
  return sanitizePreferences(DEFAULT_PROFILE_PREFERENCES);
}

export async function getProfilePreferences() {
  try {
    const res = await http.get("/api/users/me/preferences");
    return {
      success: true,
      data: sanitizePreferences(unwrapDetails(res?.data)),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: getDefaultProfilePreferences(),
    };
  }
}

export async function saveProfilePreferences(preferences) {
  try {
    const nextPreferences = sanitizePreferences(preferences);
    const res = await http.put("/api/users/me/preferences", nextPreferences);

    return {
      success: true,
      data: sanitizePreferences(unwrapDetails(res?.data)),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: sanitizePreferences(preferences),
    };
  }
}

export async function saveProfileSkillLevel(skillLevel) {
  try {
    const res = await http.put("/api/users/me/skill-level", {
      skillLevel: String(skillLevel || "").trim(),
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}
