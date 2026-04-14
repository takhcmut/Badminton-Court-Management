import { CalendarDays, LogOut, UserRound } from "lucide-react";
import styles from "../CourtHeader.module.css";

export function ProfileDropdown({ profile, onProfile, onMyBookings, onLogout }) {
  return (
    <div className={`${styles.dropdownPanel} ${styles.profileDropdownPanel}`} role="menu" aria-label="Profile menu">
      <div className={styles.profileDropdownHeader}>
        <div className={styles.profileDropdownAvatar}>{profile.initials}</div>
        <div>
          <div className={styles.profileDropdownName}>{profile.name}</div>
          <div className={styles.profileDropdownRole}>{profile.subtitle}</div>
        </div>
      </div>

      <div className={styles.dropdownActionList}>
        <button type="button" className={styles.dropdownActionButton} onClick={onProfile} role="menuitem">
          <UserRound className={styles.dropdownActionIcon} />
          <span>Profile</span>
        </button>

        <button type="button" className={styles.dropdownActionButton} onClick={onMyBookings} role="menuitem">
          <CalendarDays className={styles.dropdownActionIcon} />
          <span>My Bookings</span>
        </button>
      </div>

      <div className={styles.dropdownActionFooter}>
        <button
          type="button"
          className={`${styles.dropdownActionButton} ${styles.dropdownActionDanger}`}
          onClick={onLogout}
          role="menuitem"
        >
          <LogOut className={styles.dropdownActionIcon} />
          <span>Logout</span>
        </button>
      </div>
    </div>
  );
}
