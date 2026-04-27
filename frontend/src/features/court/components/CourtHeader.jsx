import { useEffect, useMemo, useState } from "react";
import { Bell, ChevronDown } from "lucide-react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import styles from "./CourtHeader.module.css";
import {
  clearAuthSession,
} from "../../auth/utils/authStorage";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { useHeaderOverlay } from "./header/useHeaderOverlay";
import { NotificationDropdown } from "./header/NotificationDropdown";
import { ProfileDropdown } from "./header/ProfileDropdown";
import { useNotificationCenter } from "../../notification/hooks/useNotificationCenter";

const NAV_ITEMS = [
  {
    key: "PLAYER",
    label: "Player",
    dashboardPath: "/dashboard?role=player",
    homePath: "/courts",
    allowRoles: ["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"],
  },
  {
    key: "OWNER",
    label: "Owner",
    dashboardPath: "/dashboard?role=owner",
    homePath: "/owner/courts",
    allowRoles: ["ADMIN"],
  },
  {
    key: "STAFF",
    label: "Staff",
    dashboardPath: "/dashboard?role=staff",
    homePath: "/staff/today-bookings",
    allowRoles: ["STAFF", "ADMIN"],
  },
];

const CLUB_DROPDOWN_ITEMS = [
  { key: "explore", label: "Explore Clubs", path: "/clubs" },
  { key: "mine", label: "My Clubs", path: "/my-clubs" },
  { key: "create", label: "Create Club", path: "/clubs/new" },
];

const OWNER_MANAGE_ITEMS = [
  { key: "courts", label: "My courts", path: "/owner/courts" },
  { key: "schedule", label: "Schedule", path: "/owner/courts/schedule" },
  { key: "reports", label: "Issue Reports", path: "/owner/reports" },
];

const MAIN_NAV_ITEMS = [
  { key: "dashboard", label: "Dashboard", path: "/dashboard" },
  { key: "courts", label: "Courts", path: "/courts" },
  { key: "events", label: "Event", path: "/events" },
  { key: "bookings", label: "My Bookings", path: "/my-bookings" },
  { key: "players", label: "Find Players", path: "/find-players" },
  { key: "clubs", label: "Clubs", path: "/clubs", children: CLUB_DROPDOWN_ITEMS },
];

function normalizeRoles(roles = []) {
  if (!Array.isArray(roles)) return [];
  return roles.map((role) => String(role).toUpperCase());
}

function hasAnyRole(userRoles = [], allow = []) {
  const normalizedUserRoles = normalizeRoles(userRoles);
  const normalizedAllow = normalizeRoles(allow);
  return normalizedAllow.some((role) => normalizedUserRoles.includes(role));
}

function isStaffUser(userRoles = []) {
  return normalizeRoles(userRoles).includes("STAFF");
}

function inferActiveRole(pathname, items) {
  if (pathname.startsWith("/owner")) return "OWNER";
  if (pathname.startsWith("/staff")) return "STAFF";

  const match = items.find((r) => {
    if (!r.homePath) return false;
    return isPathActive(pathname, r.homePath);
  });

  return match?.key ?? items[0]?.key ?? "PLAYER";
}

function normalizePath(path) {
  const raw = String(path || "").trim();
  if (!raw) return "/";
  if (raw === "/") return raw;
  return raw.endsWith("/") ? raw.slice(0, -1) : raw;
}

function isPathActive(pathname, targetPath, { exact = false } = {}) {
  const current = normalizePath(pathname);
  const target = normalizePath(targetPath);

  if (exact) {
    return current === target;
  }

  return current === target || current.startsWith(`${target}/`);
}

function getDisplayName(user) {
  return user?.fullName || user?.name || user?.username || user?.email || "User";
}

function getRoleSubtitle(roles = []) {
  const normalized = normalizeRoles(roles);

  if (normalized.includes("ADMIN")) return "Owner Admin";
  if (normalized.includes("STAFF")) return "Staff";
  if (normalized.includes("GUEST_PLAYER")) return "Free Player";
  if (normalized.includes("CLUB_LEADER")) return "Club Leader";
  if (normalized.includes("CLUB_MEMBER")) return "Club Member";

  return normalized[0] || "User";
}

function getInitials(name) {
  const safe = String(name || "").trim();
  if (!safe) return "U";

  const parts = safe.split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 1).toUpperCase();

  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function inferNavSection(pathname) {
  if (pathname.startsWith("/owner") || pathname.startsWith("/staff")) {
    return null;
  }

  if (
    pathname.startsWith("/my-bookings") ||
    pathname.startsWith("/confirm-booking") ||
    pathname.startsWith("/booking-confirmed") ||
    pathname.startsWith("/payment/vnpay/return")
  ) {
    return "bookings";
  }

  if (pathname.startsWith("/find-players") || pathname.startsWith("/booking-session")) {
    return "players";
  }

  if (pathname.startsWith("/clubs") || pathname.startsWith("/my-clubs")) {
    return "clubs";
  }

  if (pathname.startsWith("/events")) {
    return "events";
  }

  if (pathname.startsWith("/dashboard")) {
    return "dashboard";
  }

  return "courts";
}

function getRoleFromSearch(search) {
  const role = new URLSearchParams(search || "").get("role");
  const normalized = String(role || "").trim().toUpperCase();

  if (normalized === "OWNER") return "OWNER";
  if (normalized === "STAFF") return "STAFF";
  if (normalized === "PLAYER" || normalized === "USER") return "PLAYER";

  return null;
}

function getRoleTarget(item, pathname) {
  if (!item) return "";
  return item.homePath || item.dashboardPath || "/dashboard";
}

export function CourtHeader({
  value,
  showNavigation = true,
  showProfile = true,
  navSection,
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const [activeOverlay, setActiveOverlay] = useState(null);
  const { user, roles } = useAuthSession();
  const userRoles = normalizeRoles(roles || user?.roles || []);
  const { items: notifications, unreadCount, markAllAsRead, markAsRead } = useNotificationCenter(
    user?.id || user?.userId
  );

  const visibleItems = NAV_ITEMS.filter((item) => hasAnyRole(userRoles, item.allowRoles));
  const clubsOverlay = useHeaderOverlay("clubs", activeOverlay, setActiveOverlay);
  const manageOverlay = useHeaderOverlay("manage", activeOverlay, setActiveOverlay);
  const notificationsOverlay = useHeaderOverlay("notifications", activeOverlay, setActiveOverlay);
  const profileOverlay = useHeaderOverlay("profile", activeOverlay, setActiveOverlay);

  const activeRole =
    value ??
    getRoleFromSearch(location.search) ??
    inferActiveRole(location.pathname, visibleItems);

  const profile = useMemo(() => {
    return {
      name: getDisplayName(user),
      subtitle: getRoleSubtitle(userRoles),
      initials: getInitials(getDisplayName(user)),
    };
  }, [user, userRoles]);

  const manageActive = OWNER_MANAGE_ITEMS.some((item) => isPathActive(location.pathname, item.path));
  const inferredNavSection = navSection ?? inferNavSection(location.pathname);
  const activeNavSection = manageActive ? null : inferredNavSection;
  const showManageMenu = userRoles.includes("ADMIN");
  const mainNavItems = isStaffUser(userRoles)
    ? MAIN_NAV_ITEMS.filter((item) => item.key !== "clubs")
    : MAIN_NAV_ITEMS;

  useEffect(() => {
    setActiveOverlay(null);
  }, [location.pathname]);

  const go = (path) => {
    if (!path) return;

    if (location.pathname === path) {
      setActiveOverlay(null);
      return;
    }

    navigate(path);
    setActiveOverlay(null);
  };

  const handleLogout = () => {
    clearAuthSession();
    setActiveOverlay(null);
    navigate("/login", { replace: true });
  };

  const handleSelectNotification = async (item) => {
    await markAsRead(item.id);
    setActiveOverlay(null);
    if (item.href) {
      navigate(item.href);
    }
  };

  return (
    <header className={styles.topbar}>
      <div className={styles.topbarInner}>
        <Link className={styles.brand} to="/dashboard">
          <div className={styles.logo} aria-hidden="true">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none">
              <path
                d="M8 7.5h8M9 3h6a2 2 0 0 1 2 2v14.5a1.5 1.5 0 0 1-1.5 1.5H8.5A1.5 1.5 0 0 1 7 19.5V5a2 2 0 0 1 2-2Z"
                stroke="white"
                strokeWidth="2"
                strokeLinecap="round"
              />
              <path
                d="M12 10v8"
                stroke="white"
                strokeWidth="2"
                strokeLinecap="round"
              />
            </svg>
          </div>
          <span className={styles.brandText}>Court Booking</span>
        </Link>

        {showNavigation ? (
          <nav className={styles.mainNav} aria-label="Main navigation">
            {mainNavItems.map((item) => {
              const active = activeNavSection === item.key;

              if (item.children?.length) {
                const activeChild = item.children.some((child) => {
                  return isPathActive(location.pathname, child.path);
                });

                return (
                  <div
                    key={item.key}
                    ref={clubsOverlay.containerRef}
                    className={styles.dropdownWrap}
                    {...clubsOverlay.wrapperProps}
                  >
                    <button
                      type="button"
                      className={`${styles.mainNavLink} ${styles.dropdownTrigger} ${
                        active ? styles.mainNavLinkActive : ""
                      }`}
                      onClick={clubsOverlay.toggle}
                      aria-expanded={clubsOverlay.isOpen}
                      aria-haspopup="menu"
                    >
                      <span>{item.label}</span>
                      <ChevronDown
                        className={`${styles.mainNavCaret} ${
                          clubsOverlay.isOpen ? styles.mainNavCaretOpen : ""
                        }`}
                        aria-hidden="true"
                      />
                    </button>

                    {clubsOverlay.isOpen ? (
                      <div className={styles.dropdownMenu} role="menu" aria-label="Clubs menu">
                        {item.children.map((child) => (
                          <button
                            key={child.key}
                            type="button"
                            className={`${styles.dropdownItem} ${
                              activeChild &&
                              isPathActive(location.pathname, child.path)
                                ? styles.dropdownItemActive
                                : ""
                            }`}
                            onClick={() => go(child.path)}
                            role="menuitem"
                          >
                            {child.label}
                          </button>
                        ))}
                      </div>
                    ) : null}
                  </div>
                );
              }

              return (
                <Link
                  key={item.key}
                  className={`${styles.mainNavLink} ${active ? styles.mainNavLinkActive : ""}`}
                  to={item.path}
                >
                  {item.label}
                </Link>
              );
            })}

            {showManageMenu ? (
              <div
                ref={manageOverlay.containerRef}
                className={styles.dropdownWrap}
                {...manageOverlay.wrapperProps}
              >
                <button
                  type="button"
                  className={`${styles.manageTrigger} ${
                    manageActive ? styles.manageTriggerActive : ""
                  } ${manageOverlay.isOpen ? styles.manageTriggerOpen : ""}`}
                  onClick={manageOverlay.toggle}
                  aria-expanded={manageOverlay.isOpen}
                  aria-haspopup="menu"
                >
                  <span>Manage</span>
                  <ChevronDown
                    className={`${styles.mainNavCaret} ${manageOverlay.isOpen ? styles.mainNavCaretOpen : ""}`}
                    aria-hidden="true"
                  />
                </button>

                {manageOverlay.isOpen ? (
                  <div className={`${styles.dropdownMenu} ${styles.manageMenu}`} role="menu" aria-label="Manage menu">
                    {OWNER_MANAGE_ITEMS.map((item) => {
                      const isActive = isPathActive(location.pathname, item.path);

                      return (
                        <button
                          key={item.key}
                          type="button"
                          className={`${styles.dropdownItem} ${isActive ? styles.dropdownItemActive : ""}`}
                          onClick={() => go(item.path)}
                          role="menuitem"
                        >
                          {item.label}
                        </button>
                      );
                    })}
                  </div>
                ) : null}
              </div>
            ) : null}
          </nav>
        ) : null}

        <div className={styles.rightSection}>
          <nav className={styles.roleTabs} role="tablist" aria-label="Role switch">
            {visibleItems.map((r) => (
              <button
                key={r.key}
                type="button"
                className={`${styles.roleTab} ${activeRole === r.key ? styles.roleTabActive : ""}`}
                onClick={() => go(getRoleTarget(r, location.pathname))}
                disabled={!getRoleTarget(r, location.pathname) || r.disabled}
                title={!getRoleTarget(r, location.pathname) ? "No route available" : undefined}
              >
                {r.label}
              </button>
            ))}
          </nav>

          {showProfile ? (
            <div className={styles.profileActions}>
              <div
                ref={notificationsOverlay.containerRef}
                className={styles.dropdownWrap}
                {...notificationsOverlay.wrapperProps}
              >
                <button
                  type="button"
                  className={styles.iconButton}
                  aria-label="Notifications"
                  title="Notifications"
                  onClick={notificationsOverlay.toggle}
                >
                  <Bell size={18} strokeWidth={2} />
                  {unreadCount > 0 ? (
                    <span className={styles.notificationBadge} aria-hidden="true">
                      {unreadCount > 9 ? "9+" : unreadCount}
                    </span>
                  ) : null}
                </button>

                {notificationsOverlay.isOpen ? (
                  <NotificationDropdown
                    items={notifications}
                    unreadCount={unreadCount}
                    onMarkAllAsRead={markAllAsRead}
                    onSelect={handleSelectNotification}
                    onClose={notificationsOverlay.close}
                  />
                ) : null}
              </div>

              <div
                ref={profileOverlay.containerRef}
                className={styles.dropdownWrap}
                {...profileOverlay.wrapperProps}
              >
                <button
                  type="button"
                  className={styles.profileTrigger}
                  onClick={profileOverlay.toggle}
                  aria-label="Profile menu"
                  aria-expanded={profileOverlay.isOpen}
                  aria-haspopup="menu"
                >
                  <span className={styles.profileAvatar}>{profile.initials}</span>
                </button>

                {profileOverlay.isOpen ? (
                  <ProfileDropdown
                    profile={profile}
                    onProfile={() => go("/profile")}
                    onMyBookings={() => go("/my-bookings")}
                    onLogout={handleLogout}
                  />
                ) : null}
              </div>
            </div>
          ) : null}
        </div>
      </div>
    </header>
  );
}
