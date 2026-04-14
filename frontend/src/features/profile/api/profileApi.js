import { http } from "../../../shared/api/http";
import { extractError, extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

const PROFILE_PREFERENCES_STORAGE_KEY = "profile_preferences";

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

function readPreferencesStore() {
  if (typeof window === "undefined") {
    return {};
  }

  try {
    const raw = localStorage.getItem(PROFILE_PREFERENCES_STORAGE_KEY);
    if (!raw) return {};

    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch {
    return {};
  }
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

export async function getProfilePreferences(userId) {
  try {
    const store = readPreferencesStore();
    return {
      success: true,
      data: sanitizePreferences(store?.[userId]),
    };
  } catch (err) {
    return {
      success: false,
      message: err?.message || "Unable to load saved preferences.",
      data: getDefaultProfilePreferences(),
    };
  }
}

export async function saveProfilePreferences(userId, preferences) {
  try {
    const store = readPreferencesStore();
    const nextPreferences = sanitizePreferences(preferences);
    const nextStore = {
      ...store,
      [userId]: nextPreferences,
    };

    await new Promise((resolve) => window.setTimeout(resolve, 150));
    localStorage.setItem(PROFILE_PREFERENCES_STORAGE_KEY, JSON.stringify(nextStore));

    return {
      success: true,
      data: nextPreferences,
    };
  } catch (err) {
    return {
      success: false,
      message: err?.message || "Unable to save preferences.",
      data: sanitizePreferences(preferences),
    };
  }
}
