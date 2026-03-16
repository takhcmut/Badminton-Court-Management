// frontend/src/features/court/api/courtApi.js

import {http} from "../../../shared/api/http";

/**
 * Backend ApiResponse shape (Spring)
 * {
 *   code: "200 OK",
 *   status: "OK",
 *   details: <T>
 * }
 */

/** Try unwrap Spring ApiResponse<T> */
function unwrapDetails(payload) {
  if (!payload) return null;
  return payload.details ?? payload.data ?? payload.result ?? payload;
}
/** Extract a readable message from axios/fetch-like errors */
function extractErrorMessage(err) {
  // axios style
  const msg =
    err?.response?.data?.message ||
    err?.response?.data?.error ||
    err?.response?.data?.details ||
    err?.message;

  return typeof msg === "string" ? msg : "Something went wrong";
}

function pickArray(x) {
  if (Array.isArray(x)) return x;
  return [];
}

function normalizePaged(details, fallbackLimit) {
  // Support shapes:
  // Spring Page: { content, totalElements, totalPages, number, size, ... }
  // Custom: { items, total, page, size } (page can be 0-based or 1-based)
  // Legacy: { data: [...], meta: {...} }
  if (!details) {
    return { items: [], total: 0, page0: 0, size: fallbackLimit };
  }

  // Case A: Spring Page
  if (Array.isArray(details.content)) {
    const size = Number(details.size ?? fallbackLimit) || fallbackLimit;
    const page0 = Number(details.number ?? 0) || 0;
    const total = Number(details.totalElements ?? details.total ?? details.total_items ?? details.totalItems ?? 0) || 0;
    return { items: details.content, total, page0, size };
  }

  // Case B: Custom PagedResponse
  if (Array.isArray(details.items)) {
    const size = Number(details.size ?? details.limit ?? fallbackLimit) || fallbackLimit;

    // page might be 0-based or 1-based -> normalize to 0-based
    const rawPage = details.page ?? details.pageNumber ?? details.number ?? 0;
    let page0 = Number(rawPage) || 0;
    if (page0 >= 1 && Number.isInteger(page0)) {
      
      if (details.number == null) page0 = page0 - 1;
    }

    const total = Number(details.total ?? details.totalElements ?? details.total_items ?? details.totalItems ?? details.count ?? 0) || details.items.length;
    return { items: details.items, total, page0: Math.max(0, page0), size };
  }

  // Case C: Legacy {data, meta}
  if (Array.isArray(details.data) || details.meta) {
    const items = pickArray(details.data);
    const meta = details.meta || {};
    const size = Number(meta.size ?? meta.limit ?? fallbackLimit) || fallbackLimit;
    const page0 = Number(meta.page ?? meta.number ?? 0) || 0;
    const total = Number(meta.totalElements ?? meta.total ?? items.length) || items.length;
    return { items, total, page0, size };
  }

  // Fallback unknown
  return { items: [], total: 0, page0: 0, size: fallbackLimit };
}

/**
 * GET /api/courts?keyword&city&district&status&page&size
 * Backend: ApiResponse<PagedResponse<CourtResponse>> -> payload.details is the page
 */
export async function getCourts(params = {}) {
  const { keyword, city, ward, status, page = 0, size = 12 } = params;

  const safeSize = Math.min(50, Math.max(1, Number(size) || 12));

  const res = await http.get("/api/courts", {
    params: {
      keyword: keyword || undefined,
      city: city || undefined,
      ward: ward || undefined,
      status: status || undefined,
      page: Math.max(0, Number(page) || 0),
      size: safeSize,
    },
  });

  const details = unwrapDetails(res?.data);
  const { items, total, page0, size: pageSize } = normalizePaged(details, safeSize);

  return {
    success: true,
    data: { items, total, page: page0 + 1, limit: pageSize },
  };
}


/**
 * GET /api/courts/filter-options
 * Backend: ApiResponse<CourtFilterOptionsResponse>
 */
export async function getCourtFilterOptions() {
  const res = await http.get("/api/courts/filter-options");
  const details = unwrapDetails(res?.data) || {};

  return {
    success: true,
    data: {
      cities: Array.isArray(details.cities) ? details.cities : [],
      districtsByCity:
        details.districtsByCity && typeof details.districtsByCity === "object"
          ? details.districtsByCity
          : {},
      wardsByCity:
        details.wardsByCity && typeof details.wardsByCity === "object"
          ? details.wardsByCity
          : {},
      statuses: Array.isArray(details.statuses) ? details.statuses : [],
    },
  };
}

/**
 * GET /api/courts/owner/{ownerId}?keyword&city&ward&district&status&page&size
 * Backend: ApiResponse<PagedResponse<CourtResponse>> -> payload.details is the page
 */
export async function getCourtsForOwner(ownerId, params = {}) {
  const {
    // aliases
    q,
    limit,

    // preferred names (sync CourtListPage)
    keyword,
    city,
    ward,
    district,
    status,
    page = 0,
    size = 12,
  } = params;

  const finalKeyword = (keyword ?? q ?? "").trim();
  const finalSize = Number(size ?? limit ?? 12) || 12;
  const finalPage0 = Math.max(0, Number(page) || 0);

  try {
    const res = await http.get(`/api/courts/owner/${ownerId}`, {
      params: {
        keyword: finalKeyword ? finalKeyword : undefined,
        city: city ? String(city).trim() : undefined,
        ward: ward ? String(ward).trim() : undefined,
        district: district ? String(district).trim() : undefined,
        status: status ? String(status).trim() : undefined,
        page: finalPage0, 
        size: finalSize,
      },
    });

    const details = unwrapDetails(res?.data);
    const { items, total, page0, size: pageSize } = normalizePaged(details, finalSize);

    return {
      success: true,
      data: { items, total, page: page0 + 1, limit: pageSize },
    };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

/**
 * POST /api/courts
 * @param {object} courtRequest matches CourtRequest (backend)
 */
export async function createCourt(courtRequest) {
  try {
    const res = await http.post("/api/courts", courtRequest);
    const details = unwrapDetails(res?.data);
    return { success: true, data: details };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

export async function getCourtDetail(courtId) {
  try {
    const res = await http.get(`/api/courts/${courtId}`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function getCourtAvailability(courtId, date) {
  try {
    const res = await http.get(`/api/courts/${courtId}/availability`, {
      params: { date },
    });
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * PUT /api/courts/{id}
 * @param {string} id UUID string
 * @param {object} courtRequest matches CourtRequest (backend)
 */
export async function updateCourt(id, courtRequest) {
  try {
    const res = await http.put(`/api/courts/${id}`, courtRequest);
    const details = unwrapDetails(res?.data);
    return { success: true, data: details };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

/**
 * DELETE /api/courts/{id}
 * Backend trả 204 (NO_CONTENT) nên res.data có thể rỗng.
 * @param {string} id UUID string
 */
export async function deleteCourt(id) {
  try {
    await http.delete(`/api/courts/${id}`);
    return { success: true, data: true };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

/**
 * POST /api/uploads (multipart)
 * Backend kỳ vọng trả ApiResponse<{ url: string }> hoặc {details:{url}}
 * Trả về: { success, data: { url }, message }
 */
export async function uploadCourtImage(file) {
  try {
    const fd = new FormData();
    fd.append("file", file);

    const res = await http.post("/api/uploads", fd);

    // ApiResponse: { code, status, details: { url, filename, ... } }
    const api = res?.data;
    const details = unwrapDetails ? unwrapDetails(api) : api?.details;

    const url =
      details?.url ||
      api?.details?.url ||
      api?.data?.url || // phòng trường hợp backend khác
      "";

    return {
      success: true,
      details: {
        ...details,
        url: String(url || ""),
      },
    };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

// =========================
// Court Pricing API
// =========================

export async function getCourtPricingDetail(courtId) {
  const res = await http.get(`/api/courts/${courtId}/pricing`);
  return {
    success: true,
    data: res?.data?.details ?? null,
    message: res?.data?.message,
  };
}

export async function saveCourtPricing(courtId, payload) {
  const res = await http.put(`/api/courts/${courtId}/pricing`, payload);
  return {
    success: true,
    data: res?.data?.details ?? null,
    message: res?.data?.message,
  };
}

// =========================
// Booking API
// =========================

function toIsoStringSafe(value) {
  if (!value) return null;
  if (typeof value === "string") return value;
  if (value instanceof Date) return value.toISOString();
  return null;
}

/**
 * Merge adjacent/continuous time ranges to reduce payload items.
 * Example:
 * 08:00-09:00 + 09:00-10:00 => 08:00-10:00
 */
export function mergeContinuousBookingItems(items = []) {
  const sorted = [...items]
    .filter((x) => x?.startTime && x?.endTime)
    .sort((a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime());

  if (!sorted.length) return [];

  const merged = [];
  let current = {
    startTime: toIsoStringSafe(sorted[0].startTime),
    endTime: toIsoStringSafe(sorted[0].endTime),
    note: sorted[0].note || "",
    price: Number(sorted[0].price || 0),
  };

  for (let i = 1; i < sorted.length; i += 1) {
    const next = sorted[i];
    const nextStart = toIsoStringSafe(next.startTime);
    const nextEnd = toIsoStringSafe(next.endTime);

    const currentEndMs = new Date(current.endTime).getTime();
    const nextStartMs = new Date(nextStart).getTime();

    if (currentEndMs === nextStartMs) {
      current.endTime = nextEnd;
      current.price = Number(current.price || 0) + Number(next.price || 0);
      continue;
    }

    merged.push(current);
    current = {
      startTime: nextStart,
      endTime: nextEnd,
      note: next.note || "",
      price: Number(next.price || 0),
    };
  }

  merged.push(current);
  return merged;
}

/**
 * POST /api/bookings
 * Backend expects:
 * {
 *   courtId,
 *   BookedByUserId,
 *   isGuest,
 *   guestName,
 *   guestPhone,
 *   note,
 *   items: [{ startTime, endTime, note, price }]
 * }
 */
export async function createCourtBooking(payload) {
  try {
    const res = await http.post("/api/bookings", payload);
    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.code || "BOOKING_CREATED",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}