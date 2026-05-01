const REVIEW_TIME_ZONE = "Asia/Ho_Chi_Minh";
const ISO_DATE_TIME_PATTERN = /\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/;

const DETAILED_RATING_LABELS = [
  ["courtQuality", "Court quality"],
  ["cleanliness", "Cleanliness"],
  ["amenities", "Amenities"],
  ["lighting", "Lighting"],
  ["staffService", "Staff service"],
  ["valueForMoney", "Value for money"],
];

function toValidDate(value) {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

function formatParts(date, options) {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: REVIEW_TIME_ZONE,
    ...options,
  }).format(date);
}

export function formatReviewDateTime(value) {
  const date = toValidDate(value);
  if (!date) return "";

  return formatParts(date, {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
}

export function formatReviewTime(value) {
  const date = toValidDate(value);
  if (!date) return "";

  return formatParts(date, {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
}

function sameDisplayDate(left, right) {
  const leftDate = toValidDate(left);
  const rightDate = toValidDate(right);
  if (!leftDate || !rightDate) return false;

  return (
    formatParts(leftDate, { year: "numeric", month: "2-digit", day: "2-digit" }) ===
    formatParts(rightDate, { year: "numeric", month: "2-digit", day: "2-digit" })
  );
}

export function formatReviewSessionMeta(value) {
  const raw = String(value || "").trim();
  if (!raw) return "";

  if (!ISO_DATE_TIME_PATTERN.test(raw)) {
    return raw;
  }

  const [startRaw, endRaw] = raw.split(/\s+-\s+/);
  const start = toValidDate(startRaw);
  const end = toValidDate(endRaw);

  if (start && end) {
    const startText = formatReviewDateTime(startRaw);
    const endText = sameDisplayDate(startRaw, endRaw)
      ? formatReviewTime(endRaw)
      : formatReviewDateTime(endRaw);
    return [startText, endText].filter(Boolean).join(" - ");
  }

  if (start) {
    return formatReviewDateTime(startRaw);
  }

  return raw;
}

export function buildReviewDetailRows(detailedRatings = {}) {
  return DETAILED_RATING_LABELS
    .map(([key, label]) => {
      const value = Number(detailedRatings?.[key] || 0);
      return { key, label, value };
    })
    .filter((row) => row.value > 0);
}

export function buildReviewPhotoItems(photoUrls = []) {
  if (!Array.isArray(photoUrls)) return [];

  return photoUrls
    .map((url) => String(url || "").trim())
    .filter((url) => /^https?:\/\//i.test(url) || url.startsWith("/"))
    .map((url) => ({ url }));
}
