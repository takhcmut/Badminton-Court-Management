import { http } from "../../../shared/api/http";

function unwrapDetails(payload) {
  if (!payload) return null;
  return payload.details ?? payload.data ?? payload.result ?? payload;
}

function extractErrorMessage(err) {
  const data = err?.response?.data;

  if (typeof data?.message === "string" && data.message.trim()) {
    return data.message;
  }

  if (typeof data?.error === "string" && data.error.trim()) {
    return data.error;
  }

  if (typeof data?.details === "string" && data.details.trim()) {
    return data.details;
  }

  if (Array.isArray(data?.errors) && data.errors.length > 0) {
    const first = data.errors[0];
    if (typeof first === "string") return first;
    if (typeof first?.message === "string") return first.message;
    if (typeof first?.defaultMessage === "string") return first.defaultMessage;
  }

  return err?.message || "Something went wrong";
}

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