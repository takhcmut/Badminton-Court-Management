import { Bell, CalendarCheck2, CheckCheck, Dot, TriangleAlert, UserPlus, Users } from "lucide-react";
import styles from "../CourtHeader.module.css";

function NotificationIcon({ type }) {
  switch (type) {
    case "booking":
      return <CalendarCheck2 className={styles.dropdownItemIcon} />;
    case "club":
      return <UserPlus className={styles.dropdownItemIcon} />;
    case "social":
      return <Users className={styles.dropdownItemIcon} />;
    case "report":
      return <TriangleAlert className={styles.dropdownItemIcon} />;
    default:
      return <Bell className={styles.dropdownItemIcon} />;
  }
}

export function NotificationDropdown({
  items = [],
  unreadCount = 0,
  onMarkAllAsRead,
  onSelect,
  onClose,
}) {
  return (
    <div className={styles.dropdownPanel} role="dialog" aria-label="Notifications">
      <div className={styles.dropdownHeader}>
        <div>
          <div className={styles.dropdownTitle}>Notifications</div>
          <div className={styles.dropdownSubtitle}>
            {unreadCount} unread notification{unreadCount === 1 ? "" : "s"}
          </div>
        </div>

        <button
          type="button"
          className={styles.dropdownInlineAction}
          onClick={onMarkAllAsRead}
          disabled={unreadCount === 0}
        >
          <CheckCheck className={styles.inlineActionIcon} />
          <span>Mark all as read</span>
        </button>
      </div>

      {items.length > 0 ? (
        <div className={styles.dropdownList}>
          {items.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`${styles.dropdownListItem} ${item.read ? styles.dropdownListItemRead : ""}`}
              onClick={() => onSelect?.(item)}
            >
              <div className={styles.dropdownItemLeading}>
                <NotificationIcon type={item.type} />
              </div>

              <div className={styles.dropdownItemBody}>
                <div className={styles.dropdownItemTitleRow}>
                  <span className={styles.dropdownItemTitle}>{item.title}</span>
                  {!item.read ? <Dot className={styles.dropdownUnreadDot} /> : null}
                </div>
                <div className={styles.dropdownItemText}>{item.message}</div>
                <div className={styles.dropdownItemMeta}>{item.timeLabel}</div>
              </div>
            </button>
          ))}
        </div>
      ) : (
        <div className={styles.dropdownEmptyState}>You are all caught up.</div>
      )}

      <div className={styles.dropdownActionFooter}>
        <button type="button" className={styles.dropdownActionButton} onClick={onClose}>
          Close
        </button>
      </div>
    </div>
  );
}
