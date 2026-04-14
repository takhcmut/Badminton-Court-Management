import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

function normalizeInbox(details) {
  return {
    unreadCount: Number(details?.unreadCount || 0),
    items: Array.isArray(details?.items) ? details.items : [],
  };
}

export async function getNotificationInbox() {
  try {
    const res = await http.get("/api/notifications");
    return {
      success: true,
      data: normalizeInbox(unwrapDetails(res?.data)),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: { unreadCount: 0, items: [] },
    };
  }
}

export async function markAllNotificationsAsRead() {
  try {
    const res = await http.post("/api/notifications/mark-all-read");
    return {
      success: true,
      data: normalizeInbox(unwrapDetails(res?.data)),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: { unreadCount: 0, items: [] },
    };
  }
}

export async function markNotificationAsRead(notificationId) {
  try {
    const res = await http.post(`/api/notifications/${notificationId}/read`);
    return {
      success: true,
      data: normalizeInbox(unwrapDetails(res?.data)),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: { unreadCount: 0, items: [] },
    };
  }
}
