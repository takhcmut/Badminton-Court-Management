const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "";

export const DEFAULT_CLUB_IMAGE =
  "https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=1400&q=80";

export const DEFAULT_COURT_IMAGE =
  "https://images.unsplash.com/photo-1521412644187-c49fa049e84d?q=80&w=1600&auto=format&fit=crop";

export const DEFAULT_PROFILE_IMAGE =
  "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=800&q=80";

function toAbsoluteBaseUrl() {
  try {
    return API_BASE_URL ? new URL(API_BASE_URL) : null;
  } catch {
    return null;
  }
}

export function normalizeStoredMediaPath(rawUrl) {
  const value = typeof rawUrl === "string" ? rawUrl.trim() : "";
  if (!value) return "";

  const lower = value.toLowerCase();
  if (lower.startsWith("data:") || lower.startsWith("blob:")) {
    return value;
  }

  if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
    return value.startsWith("/") ? value : `/${value}`;
  }

  try {
    const url = new URL(value);
    const apiBaseUrl = toAbsoluteBaseUrl();

    if (apiBaseUrl && url.origin === apiBaseUrl.origin) {
      return `${url.pathname}${url.search}` || url.pathname;
    }
  } catch {
    return value;
  }

  return value;
}

export function resolveMediaUrl(rawUrl, fallback = "") {
  const value = normalizeStoredMediaPath(rawUrl);
  if (!value) return fallback;

  const lower = value.toLowerCase();
  if (
    lower.startsWith("http://") ||
    lower.startsWith("https://") ||
    lower.startsWith("data:") ||
    lower.startsWith("blob:")
  ) {
    return value;
  }

  const base = String(API_BASE_URL || "").replace(/\/$/, "");
  if (!base) {
    return value.startsWith("/") ? value : `/${value}`;
  }

  return value.startsWith("/") ? `${base}${value}` : `${base}/${value}`;
}

export function getClubImageUrl(url) {
  return resolveMediaUrl(url, DEFAULT_CLUB_IMAGE);
}

export function getCourtImageUrl(url) {
  return resolveMediaUrl(url, DEFAULT_COURT_IMAGE);
}

export function getProfileImageUrl(url) {
  return resolveMediaUrl(url, DEFAULT_PROFILE_IMAGE);
}
