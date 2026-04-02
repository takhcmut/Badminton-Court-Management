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
      data: { items: [] },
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
 * Lấy sân mà user hiện tại đang quản lý/phụ trách
 * Backend hiện đang trả OWNER | STAFF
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