export function eventTypeLabel(type) {
  const raw = String(type || "tournament").toLowerCase().replace(/_/g, " ");
  return raw.charAt(0).toUpperCase() + raw.slice(1);
}

export function statusLabel(status) {
  const raw = String(status || "OPEN_REGISTRATION").toUpperCase();
  if (raw === "OPEN_REGISTRATION") return "Upcoming";
  const text = raw.toLowerCase().replace(/_/g, " ");
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function formatEventDate(value) {
  const date = parseSupportedDate(value);
  if (!date) return "Invalid date";
  return new Intl.DateTimeFormat("en-US", {
    month: "long",
    day: "numeric",
    year: "numeric",
  }).format(date);
}

export function formatEventTime(value) {
  const date = parseSupportedDate(value);
  if (!date) return "";
  return new Intl.DateTimeFormat("en-US", {
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

export function formatDateTime(value) {
  const date = parseSupportedDate(value);
  if (!date) return "Invalid date";
  return new Intl.DateTimeFormat("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

export function toDatetimeLocal(value) {
  const date = parseSupportedDate(value);
  if (!date) return "";
  const offset = date.getTimezoneOffset();
  const local = new Date(date.getTime() - offset * 60 * 1000);
  return local.toISOString().slice(0, 16);
}

export function fromDatetimeLocal(value) {
  const date = parseSupportedDate(value);
  if (!date) return "";
  return date.toISOString();
}

export function parseSupportedDate(value) {
  if (!value) return null;
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return null;

  const year = date.getFullYear();
  if (year < 2000 || year > 2100) return null;

  return date;
}
