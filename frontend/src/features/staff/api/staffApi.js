import { http } from "../../../shared/api/http";
import {
  extractErrorMessage,
  unwrapDetails,
} from "../../../shared/utils/courtApiHelper";

export async function getAssignableStaffUsers(params = {}) {
  try {
    const res = await http.get("/api/users/staff", {
      params: {
        keyword: params.keyword || undefined,
      },
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Fetch staff users successful",
    };
  } catch (err) {
    return {
      success: false,
      data: { items: [] },
      message: extractErrorMessage(err),
    };
  }
}

export async function getCourtStaffAssignments({ courtId }) {
  try {
    const res = await http.get(`/api/courts/${courtId}/staff-assignments`);

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Fetch court staff assignments successful",
    };
  } catch (err) {
    return {
      success: false,
      data: [],
      message: extractErrorMessage(err),
    };
  }
}

export async function assignCourtStaff({ courtId, userId, actorId, note }) {
  try {
    const res = await http.post(`/api/courts/${courtId}/staff-assignments`, {
      userId,
      actorId,
      note,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Assign staff successful",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function deactivateCourtStaff({ assignmentId, actorId, note }) {
  try {
    const res = await http.patch(
      `/api/courts/staff-assignments/${assignmentId}/deactivate`,
      {
        actorId,
        note,
      }
    );

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Deactivate staff successful",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

/**
 * Get all courts owned by the current owner/admin.
 * Backend response shape:
 * {
 *   data: CourtResponse[],
 *   meta: { page, size, totalElements, totalPages, hasNext, hasPrevious }
 * }
 */
export async function getMyCourts(params = {}) {
  try {
    const res = await http.get("/api/courts/my", {
      params: {
        keyword: params.keyword || undefined,
        city: params.city || undefined,
        ward: params.ward || undefined,
        status: params.status || undefined,
        page: Math.max(0, Number(params.page) || 0),
        size: Math.min(100, Math.max(1, Number(params.size) || 100)),
      },
    });

    const details = unwrapDetails(res?.data) || {};
    const data = Array.isArray(details?.data) ? details.data : [];
    const meta = details?.meta || {};

    return {
      success: true,
      data: {
        items: data,
        total: Number(meta?.totalElements || 0),
        page: Number(meta?.page || 0),
        size: Number(meta?.size || params.size || 100),
        totalPages: Number(meta?.totalPages || 0),
        hasNext: Boolean(meta?.hasNext),
        hasPrevious: Boolean(meta?.hasPrevious),
      },
      message: "Fetch my courts successful",
    };
  } catch (err) {
    return {
      success: false,
      data: {
        items: [],
        total: 0,
        page: 0,
        size: Number(params.size || 100),
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      },
      message: extractErrorMessage(err),
    };
  }
}

/**
 * Get the single court currently managed/assigned to the current user.
 * Suitable for staff view.
 */
export async function getMyManagedCourt() {
  try {
    const res = await http.get("/api/courts/my-managed-court");

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Fetch my managed court successful",
    };
  } catch (err) {
    return {
      success: false,
      data: null,
      message: extractErrorMessage(err),
    };
  }
}