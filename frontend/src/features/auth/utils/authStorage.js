const ACCESS_TOKEN_KEY = "access_token";
const AUTH_USER_KEY = "auth_user";

export function saveAuthSession(authData, remember = true) {
  const storage = remember ? localStorage : sessionStorage;

  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(AUTH_USER_KEY);
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(AUTH_USER_KEY);

  storage.setItem(ACCESS_TOKEN_KEY, authData?.accessToken || "");
  storage.setItem(AUTH_USER_KEY, JSON.stringify(authData?.user || null));
}

export function getAccessToken() {
  return (
    localStorage.getItem(ACCESS_TOKEN_KEY) ||
    sessionStorage.getItem(ACCESS_TOKEN_KEY) ||
    ""
  );
}

export function getCurrentUser() {
  const raw =
    localStorage.getItem(AUTH_USER_KEY) ||
    sessionStorage.getItem(AUTH_USER_KEY);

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
}

export function getDefaultRouteByRoles(roles = []) {
  const normalized = Array.isArray(roles)
    ? roles.map((x) => String(x).toUpperCase())
    : [];

  if (normalized.includes("OWNER")) return "/owner/courts";
  if (normalized.includes("STAFF")) return "/owner/courts";
  return "/courts";
}

export function isAuthenticated() {
  return !!getAccessToken();
}