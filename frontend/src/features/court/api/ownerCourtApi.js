import { http } from "../../../shared/api/http";
import { extractErrorMessage, normalizePaged, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function getCourtsForOwner(ownerId, params = {}) {
  const {
    q,
    limit,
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
        keyword: finalKeyword || undefined,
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

export async function getMyOwnerCourts(params = {}) {
  const { page = 0, size = 12, ...rest } = params;
  const safeSize = Math.min(50, Math.max(1, Number(size) || 12));
  const safePage = Math.max(0, Number(page) || 0);

  try {
    const res = await http.get("/api/courts/my", {
      params: {
        ...rest,
        page: safePage,
        size: safeSize,
      },
    });

    const details = unwrapDetails(res?.data);
    const { items, total, page0, size: pageSize } = normalizePaged(details, safeSize);

    return {
      success: true,
      data: { items, total, page: page0 + 1, limit: pageSize },
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function getMyCourtDetail(courtId) {
  try {
    const res = await http.get(`/api/courts/my/${courtId}`);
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

export async function getMyCourtAvailability(courtId, date) {
  try {
    const res = await http.get(`/api/courts/my/${courtId}/availability`, {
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

export async function getMyOwnerDashboardSummary() {
  try {
    const res = await http.get("/api/courts/my/dashboard-summary");
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: {
        totalCourts: 0,
        activeBookings: 0,
        totalRevenue: 0,
        totalReports: 0,
      },
    };
  }
}
