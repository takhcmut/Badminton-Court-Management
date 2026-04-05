import { useMemo } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import styles from "./CourtHeader.module.css";
import {
  clearAuthSession,
  getCurrentUser,
} from "../../auth/utils/authStorage";

const NAV_ITEMS = [
  {
    key: "PLAYER",
    label: "Player",
    path: "/courts",
    allowRoles: ["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"],
  },
  {
    key: "OWNER",
    label: "Owner",
    path: "/owner/courts",
    allowRoles: ["ADMIN"],
  },
  {
    key: "STAFF",
    label: "Staff",
    path: "/staff/today-bookings",
    allowRoles: ["STAFF", "ADMIN"],
  },
];

function hasAnyRole(userRoles = [], allow = []) {
  return allow.some((role) => userRoles.includes(role));
}

function inferActiveRole(pathname, items) {
  const match = items.find((r) => {
    if (!r.path) return false;
    return pathname === r.path || pathname.startsWith(`${r.path}/`);
  });
  return match?.key ?? items[0]?.key ?? "PLAYER";
}

function getDisplayName(user) {
  return (
    user?.fullName ||
    user?.name ||
    user?.username ||
    user?.email ||
    "User"
  );
}

function getRoleSubtitle(roles = []) {
  const normalized = roles.map((r) => String(r).toUpperCase());

  if (normalized.includes("ADMIN")) return "OWNER ADMIN";
  if (normalized.includes("STAFF")) return "STAFF";
  if (normalized.includes("GUEST_PLAYER")) return "GUEST PLAYER";
  if (normalized.includes("CLUB_LEADER")) return "CLUB LEADER";
  if (normalized.includes("CLUB_MEMBER")) return "CLUB MEMBER";

  return normalized[0] || "USER";
}

export function CourtHeader({ value }) {
  const location = useLocation();
  const navigate = useNavigate();

  const user = getCurrentUser();
  const userRoles = user?.roles || [];

  const visibleItems = NAV_ITEMS.filter((item) =>
    hasAnyRole(userRoles, item.allowRoles)
  );

  const activeRole =
    value ??
    (location.pathname.startsWith("/staff")
      ? "STAFF"
      : location.pathname.startsWith("/owner")
      ? "OWNER"
      : inferActiveRole(location.pathname, visibleItems));

  const profile = useMemo(() => {
    return {
      name: getDisplayName(user),
      subtitle: getRoleSubtitle(userRoles),
    };
  }, [user, userRoles]);

  const go = (path) => {
    if (!path) return;
    if (location.pathname === path) return;
    navigate(path);
  };

  const handleLogout = () => {
    clearAuthSession();
    navigate("/login", { replace: true });
  };

  return (
    <header className={styles.topbar}>
      <div className={styles.topbarInner}>
        <div className={styles.brand}>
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
        </div>

        <div className={styles.rightSection}>
          <div className={styles.userBox}>
            <div className={styles.userName}>{profile.name}</div>
            <div className={styles.userRole}>{profile.subtitle}</div>
          </div>

          <button
            type="button"
            className={styles.logoutButton}
            onClick={handleLogout}
            aria-label="Logout"
            title="Logout"
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
              <path
                d="M15 3H9a2 2 0 0 0-2 2v3"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
              />
              <path
                d="M10 17v2a2 2 0 0 0 2 2h3"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
              />
              <path
                d="M21 12H9"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
              />
              <path
                d="M18 8l4 4-4 4"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </button>

          <nav className={styles.roleTabs} role="tablist" aria-label="Role switch">
            {visibleItems.map((r) => (
              <button
                key={r.key}
                type="button"
                className={`${styles.roleTab} ${
                  activeRole === r.key ? styles.roleTabActive : ""
                }`}
                onClick={() => go(r.path)}
                disabled={!r.path || r.disabled}
                title={!r.path ? "No route available" : undefined}
              >
                {r.label}
              </button>
            ))}
          </nav>
        </div>
      </div>
    </header>
  );
}