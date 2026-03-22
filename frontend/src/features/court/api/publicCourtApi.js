import { http } from "../../../shared/api/http";
import { extractErrorMessage, normalizePaged, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function getCourts(params = {}) {
  const { keyword, city, ward, status, page = 0, size = 12 } = params;
  const safeSize = Math.min(50, Math.max(1, Number(size) || 12));

  try {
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

export async function getCourtFilterOptions() {
  try {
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
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}