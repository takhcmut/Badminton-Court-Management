export function eventTypeLabel(type) {
  return String(type || "tournament").toLowerCase();
}

export function statusLabel(status) {
  const raw = String(status || "OPEN_REGISTRATION").toUpperCase();
  if (raw === "OPEN_REGISTRATION") return "upcoming";
  return raw.toLowerCase().replace(/_/g, " ");
}

export function formatEventDate(value) {
  if (!value) return "";
  return new Intl.DateTimeFormat("en-US", {
    month: "long",
    day: "numeric",
    year: "numeric",
  }).format(new Date(value));
}

export function formatEventTime(value) {
  if (!value) return "";
  return new Intl.DateTimeFormat("en-US", {
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

export function formatDateTime(value) {
  if (!value) return "";
  return new Intl.DateTimeFormat("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

export function toDatetimeLocal(value) {
  if (!value) return "";
  const date = new Date(value);
  const offset = date.getTimezoneOffset();
  const local = new Date(date.getTime() - offset * 60 * 1000);
  return local.toISOString().slice(0, 16);
}

export function fromDatetimeLocal(value) {
  if (!value) return "";
  return new Date(value).toISOString();
}
