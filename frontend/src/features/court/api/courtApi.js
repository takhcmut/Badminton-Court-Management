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
  if (payload && typeof payload === "object" && "details" in payload) return payload.details;
  return payload;
}

/** Extract a readable message from axios/fetch-like errors */
function extractErrorMessage(err) {
  // axios style
  const msg =
    err?.response?.data?.message ||
    err?.response?.data?.error ||
    err?.response?.data?.details ||
    err?.message;

  return typeof msg === "string" ? msg : "Có lỗi xảy ra";
}


/**
 * GET /api/courts?keyword&city&district&status&page&size
 * UI needs: {success, message, data:{items,total,page,limit}}
 *
 * @param {{ q?: string, city?: string, district?: string, status?: string, page?: number, limit?: number }} params
 */
export async function getCourts(params = {}) {
  const {
    q = "",
    city,
    district,
    status,
    page = 1,     // UI page bắt đầu từ 1
    limit = 12,   // UI limit
  } = params;

  try {
    const res = await http.get("/api/courts", {
      params: {
        keyword: q || undefined,
        city: city || undefined,
        district: district || undefined,
        status: status || undefined,
        page: Math.max(0, (page ?? 1) - 1), // BE page bắt đầu từ 0
        size: limit,
      },
    });

    const details = unwrapDetails(res?.data) || {};
    const items = Array.isArray(details?.data) ? details.data : [];
    const meta = details?.meta || {};

    return {
      success: true,
      data: {
        items,
        total: Number(meta?.totalElements ?? items.length),
        page: Number(meta?.page ?? 0) + 1,          // trả về lại dạng 1-based cho UI
        limit: Number(meta?.size ?? limit),
      },
    };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

/**
 * GET /api/courts/owner/{ownerId}?keyword&status&page&size
 *
 * @param {string} ownerId UUID string
 * @param {{ q?: string, status?: string, page?: number, limit?: number }} params
 */
export async function getCourtsForOwner(ownerId, params = {}) {
  const { q = "", status, page = 1, limit = 12 } = params;

  try {
    const res = await http.get(`/api/courts/owner/${ownerId}`, {
      params: {
        keyword: q || undefined,
        status: status || undefined,
        page: Math.max(0, (page ?? 1) - 1),
        size: limit,
      },
    });

    const details = unwrapDetails(res?.data) || {};
    const items = Array.isArray(details?.data) ? details.data : [];
    const meta = details?.meta || {};

    return {
      success: true,
      data: {
        items,
        total: Number(meta?.totalElements ?? items.length),
        page: Number(meta?.page ?? 0) + 1,
        limit: Number(meta?.size ?? limit),
      },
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
