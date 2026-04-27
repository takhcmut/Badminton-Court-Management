const ACCESS_TOKEN_KEY = "access_token";
const AUTH_USER_KEY = "auth_user";
const AUTH_EVENT = "auth-session-changed";

let cachedToken = null;
let cachedUserRaw = null;
let cachedSnapshot = {
  accessToken: "",
  user: null,
  roles: [],
  loggedIn: false,
};

function emitAuthChanged() {
  window.dispatchEvent(new Event(AUTH_EVENT));
}

function readStorageValue(key) {
  return localStorage.getItem(key) ?? sessionStorage.getItem(key) ?? null;
}

export function saveAuthSession(authData, remember = true) {
  const storage = remember ? localStorage : sessionStorage;

  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(AUTH_USER_KEY);
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(AUTH_USER_KEY);

  storage.setItem(ACCESS_TOKEN_KEY, authData?.accessToken || "");
  storage.setItem(AUTH_USER_KEY, JSON.stringify(authData?.user || null));

  emitAuthChanged();
}

export function getAccessToken() {
  return readStorageValue(ACCESS_TOKEN_KEY) || "";
}

export function getCurrentUser() {
  const raw = readStorageValue(AUTH_USER_KEY);

  if (!raw) return null;

  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

function parseJwtPayload(token) {
  if (!token) return null;

  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;

    const base64Url = parts[1];
    const base64 = base64Url.replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64.padEnd(
      base64.length + ((4 - (base64.length % 4)) % 4),
      "="
    );

    return JSON.parse(atob(padded));
  } catch {
    return null;
  }
}

export function getTokenPayload() {
  return parseJwtPayload(getAccessToken());
}

export function getCurrentUserId() {
  const user = getCurrentUser();

  if (user?.id) return user.id;
  if (user?.userId) return user.userId;
  if (user?.sub) return user.sub;

  return getTokenPayload()?.sub ?? null;
}

export function clearAuthSession() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(AUTH_USER_KEY);
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(AUTH_USER_KEY);

  emitAuthChanged();
}

export function isAuthenticated() {
  return !!getAccessToken();
}

export function getDefaultRouteByRoles(roles = []) {
  const normalized = Array.isArray(roles) ? roles.map((role) => {
    const value = String(role).toUpperCase();
    return value === "OWNER_ADMIN" ? "OWNER" : value;
  }) : [];

  if (normalized.includes("STAFF") && !normalized.includes("ADMIN")) {
    return "/staff/today-bookings";
  }

  if (normalized.includes("OWNER") && !normalized.includes("ADMIN")) {
    return "/owner/courts";
  }

  if (
    normalized.includes("GUEST_PLAYER") ||
    normalized.includes("CLUB_LEADER") ||
    normalized.includes("CLUB_MEMBER")
  ) {
    return "/courts";
  }

  return "/dashboard";
}

export function getAuthSnapshot() {
  const token = readStorageValue(ACCESS_TOKEN_KEY) || "";
  const userRaw = readStorageValue(AUTH_USER_KEY);

  if (token === cachedToken && userRaw === cachedUserRaw) {
    return cachedSnapshot;
  }

  let user = null;
  try {
    user = userRaw ? JSON.parse(userRaw) : null;
  } catch {
    user = null;
  }

  const roles = Array.isArray(user?.roles)
    ? user.roles.map((x) => {
        const value = String(x).toUpperCase();
        return value === "OWNER_ADMIN" ? "OWNER" : value;
      })
    : [];

  cachedToken = token;
  cachedUserRaw = userRaw;
  cachedSnapshot = {
    accessToken: token,
    user,
    roles,
    loggedIn: !!token,
  };

  return cachedSnapshot;
}

export function subscribeAuth(listener) {
  const handler = () => listener();

  window.addEventListener(AUTH_EVENT, handler);
  window.addEventListener("storage", handler);

  return () => {
    window.removeEventListener(AUTH_EVENT, handler);
    window.removeEventListener("storage", handler);
  };
}
