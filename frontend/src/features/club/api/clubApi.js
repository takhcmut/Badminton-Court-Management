import { http } from "../../../shared/api/http";
import {
  extractError,
  extractErrorMessage,
  normalizePaged,
  unwrapDetails,
} from "../../../shared/utils/courtApiHelper";

export async function getExploreClubs(params = {}) {
  const { keyword, skillLevel, district, page = 0, size = 12 } = params;
  const safeSize = Math.min(50, Math.max(1, Number(size) || 12));

  try {
    const res = await http.get("/api/clubs", {
      params: {
        keyword: keyword || undefined,
        skillLevel: skillLevel || undefined,
        district: district || undefined,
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
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
      data: { items: [], total: 0, page: 1, limit: safeSize },
    };
  }
}

export async function getClubFilterOptions() {
  try {
    const res = await http.get("/api/clubs/filter-options");
    const details = unwrapDetails(res?.data) || {};

    return {
      success: true,
      data: {
        skillLevels: Array.isArray(details.skillLevels) ? details.skillLevels : [],
        districts: Array.isArray(details.districts) ? details.districts : [],
      },
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: { skillLevels: [], districts: [] },
    };
  }
}

export async function getClubDetail(clubId) {
  try {
    const res = await http.get(`/api/clubs/${clubId}`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function getMyClubs() {
  try {
    const res = await http.get("/api/clubs/my");
    const details = unwrapDetails(res?.data) || {};

    return {
      success: true,
      data: {
        managedClubs: Array.isArray(details.managedClubs) ? details.managedClubs : [],
        joinedClubs: Array.isArray(details.joinedClubs) ? details.joinedClubs : [],
        pendingInvitations: Array.isArray(details.pendingInvitations) ? details.pendingInvitations : [],
      },
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
      data: { managedClubs: [], joinedClubs: [], pendingInvitations: [] },
    };
  }
}

export async function getClubManagement(clubId) {
  try {
    const res = await http.get(`/api/clubs/${clubId}/management`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function createClub(payload) {
  try {
    const res = await http.post("/api/clubs", payload);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function updateClub(clubId, payload) {
  try {
    const res = await http.put(`/api/clubs/${clubId}`, payload);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function deleteClub(clubId) {
  try {
    await http.delete(`/api/clubs/${clubId}`);
    return { success: true };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function submitClubJoinRequest(clubId, message) {
  try {
    const res = await http.post(`/api/clubs/${clubId}/join-requests`, {
      message: message || "",
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function approveClubJoinRequest(clubId, requestId) {
  try {
    const res = await http.post(`/api/clubs/${clubId}/join-requests/${requestId}/approve`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function rejectClubJoinRequest(clubId, requestId) {
  try {
    const res = await http.post(`/api/clubs/${clubId}/join-requests/${requestId}/reject`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function inviteClubMember(clubId, userId) {
  try {
    const res = await http.post(`/api/clubs/${clubId}/members`, { userId });
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function removeClubMember(clubId, memberUserId) {
  try {
    await http.delete(`/api/clubs/${clubId}/members/${memberUserId}`);
    return { success: true };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function leaveClub(clubId) {
  try {
    await http.delete(`/api/clubs/${clubId}/members/me`);
    return { success: true };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function updateClubMemberRole(clubId, memberUserId, role) {
  try {
    const res = await http.put(`/api/clubs/${clubId}/members/${memberUserId}/role`, { role });
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function searchInvitableUsers(keyword) {
  const normalizedKeyword = String(keyword || "").trim();
  if (normalizedKeyword.length < 2) {
    return {
      success: true,
      data: [],
    };
  }

  try {
    const res = await http.get("/api/users/search", {
      params: {
        keyword: normalizedKeyword,
      },
    });

    const details = unwrapDetails(res?.data) || {};
    return {
      success: true,
      data: Array.isArray(details.items) ? details.items : [],
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
      data: [],
    };
  }
}

export async function acceptClubInvitation(invitationId) {
  try {
    const res = await http.post(`/api/clubs/invitations/${invitationId}/accept`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}

export async function declineClubInvitation(invitationId) {
  try {
    const res = await http.post(`/api/clubs/invitations/${invitationId}/decline`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      error: extractError(err),
    };
  }
}
