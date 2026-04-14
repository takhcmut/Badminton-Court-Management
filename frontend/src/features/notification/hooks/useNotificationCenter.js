import { useEffect, useMemo, useState } from "react";
import {
  getNotificationInbox,
  markAllNotificationsAsRead,
  markNotificationAsRead,
} from "../api/notificationApi";

function formatRelativeTime(value) {
  if (!value) return "";

  const timestamp = new Date(value).getTime();
  if (Number.isNaN(timestamp)) return "";

  const diffMs = Date.now() - timestamp;
  const diffMinutes = Math.max(0, Math.floor(diffMs / 60000));

  if (diffMinutes < 1) return "Just now";
  if (diffMinutes < 60) return `${diffMinutes}m ago`;

  const diffHours = Math.floor(diffMinutes / 60);
  if (diffHours < 24) return `${diffHours}h ago`;

  const diffDays = Math.floor(diffHours / 24);
  if (diffDays < 7) return `${diffDays}d ago`;

  return new Date(value).toLocaleDateString("en-GB");
}

function normalizeItem(item) {
  const readAt = item?.readAt || null;

  return {
    id: item?.id,
    type: item?.type || "general",
    title: item?.title || "Notification",
    message: item?.message || "",
    href: item?.actionUrl || null,
    actionUrl: item?.actionUrl || null,
    createdAt: item?.createdAt || null,
    readAt,
    read: Boolean(item?.read || readAt),
    timeLabel: formatRelativeTime(item?.createdAt),
  };
}

function normalizeInbox(data) {
  const items = Array.isArray(data?.items) ? data.items.map(normalizeItem) : [];
  return {
    unreadCount: Number(data?.unreadCount || 0),
    items,
  };
}

export function useNotificationCenter(userId) {
  const [inbox, setInbox] = useState({ unreadCount: 0, items: [] });

  useEffect(() => {
    let cancelled = false;

    async function loadInbox() {
      if (!userId) {
        setInbox({ unreadCount: 0, items: [] });
        return;
      }

      const result = await getNotificationInbox();
      if (cancelled) return;

      setInbox(normalizeInbox(result?.data));
    }

    loadInbox();
    return () => {
      cancelled = true;
    };
  }, [userId]);

  const markAllAsRead = async () => {
    if (!userId) return;

    const result = await markAllNotificationsAsRead();
    if (result?.success) {
      setInbox(normalizeInbox(result.data));
    }
  };

  const markAsRead = async (notificationId) => {
    if (!userId || !notificationId) return;

    const notification = inbox.items.find((item) => item.id === notificationId);
    if (notification?.read) return;

    const result = await markNotificationAsRead(notificationId);
    if (result?.success) {
      setInbox(normalizeInbox(result.data));
    }
  };

  const items = useMemo(() => inbox.items, [inbox.items]);

  return {
    items,
    unreadCount: inbox.unreadCount,
    markAllAsRead,
    markAsRead,
  };
}
