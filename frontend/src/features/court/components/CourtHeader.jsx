import { useEffect, useMemo, useRef, useState } from "react";
import { Bell, ChevronDown, LogOut } from "lucide-react";
import { Link, useLocation, useNavigate } from "react-router-dom";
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

const CLUB_DROPDOWN_ITEMS = [
  { key: "explore", label: "Explore Clubs", path: "/clubs" },
  { key: "mine", label: "My Clubs", path: "/my-clubs" },
  { key: "create", label: "Create Club", path: "/clubs/new" },
];

const MAIN_NAV_ITEMS = [
  { key: "courts", label: "Courts", path: "/courts" },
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

function inferActiveRole(pathname, items) {
  const match = items.find((r) => {
    if (!r.path) return false;
    return pathname === r.path || pathname.startsWith(`${r.path}/`);
  });

  return match?.key ?? items[0]?.key ?? "PLAYER";
}

function getDisplayName(user) {
  return user?.fullName || user?.name || user?.username || user?.email || "User";
}

function getRoleSubtitle(roles = []) {
  const normalized = normalizeRoles(roles);

  if (normalized.includes("ADMIN")) return "Owner Admin";
  if (normalized.includes("STAFF")) return "Staff";
  if (normalized.includes("GUEST_PLAYER")) return "Guest Player";
  if (normalized.includes("CLUB_LEADER")) return "Club Leader";
  if (normalized.includes("CLUB_MEMBER")) return "Club Member";

  return normalized[0] || "User";
}

function inferNavSection(pathname) {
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

  return "courts";
}

export function CourtHeader({
  value,
  showNavigation = true,
  showProfile = true,
  navSection,
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const dropdownRef = useRef(null);

  const [clubsOpen, setClubsOpen] = useState(false);

  const user = getCurrentUser();
  const userRoles = normalizeRoles(user?.roles || []);

  const visibleItems = NAV_ITEMS.filter((item) => hasAnyRole(userRoles, item.allowRoles));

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

  const activeNavSection = navSection ?? inferNavSection(location.pathname);

  useEffect(() => {
    setClubsOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!clubsOpen) return undefined;

    const handlePointerDown = (event) => {
      if (dropdownRef.current?.contains(event.target)) return;
      setClubsOpen(false);
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setClubsOpen(false);
      }
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [clubsOpen]);

  const go = (path) => {
    if (!path) return;

    if (location.pathname === path) {
      setClubsOpen(false);
      return;
    }

    navigate(path);
    setClubsOpen(false);
  };

  const handleLogout = () => {
    clearAuthSession();
    navigate("/login", { replace: true });
  };

  return (
    <header className={styles.topbar}>
      <div className={styles.topbarInner}>
        <Link className={styles.brand} to="/courts">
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
            {MAIN_NAV_ITEMS.map((item) => {
              const active = activeNavSection === item.key;

              if (item.children?.length) {
                const activeChild = item.children.some((child) => {
                  return (
                    location.pathname === child.path ||
                    location.pathname.startsWith(`${child.path}/`)
                  );
                });

                return (
                  <div key={item.key} ref={dropdownRef} className={styles.dropdownWrap}>
                    <button
                      type="button"
                      className={`${styles.mainNavLink} ${styles.dropdownTrigger} ${
                        active ? styles.mainNavLinkActive : ""
                      }`}
                      onClick={() => setClubsOpen((prev) => !prev)}
                      aria-expanded={clubsOpen}
                      aria-haspopup="menu"
                    >
                      <span>{item.label}</span>
                      <ChevronDown
                        className={`${styles.mainNavCaret} ${
                          clubsOpen ? styles.mainNavCaretOpen : ""
                        }`}
                        aria-hidden="true"
                      />
                    </button>

                    {clubsOpen ? (
                      <div className={styles.dropdownMenu} role="menu" aria-label="Clubs menu">
                        {item.children.map((child) => (
                          <button
                            key={child.key}
                            type="button"
                            className={`${styles.dropdownItem} ${
                              activeChild &&
                              (location.pathname === child.path ||
                                location.pathname.startsWith(`${child.path}/`))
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
          </nav>
        ) : null}

        <div className={styles.rightSection}>
          {showProfile ? (
            <div className={styles.profileActions}>
              <div className={styles.userBox}>
                <div className={styles.userName}>{profile.name}</div>
                <div className={styles.userRole}>{profile.subtitle}</div>
              </div>

              <button
                type="button"
                className={styles.iconButton}
                aria-label="Notifications"
                title="Notifications"
                onClick={() => {}}
              >
                <Bell size={18} strokeWidth={2} />
                <span className={styles.notificationDot} aria-hidden="true" />
              </button>

              <button
                type="button"
                className={styles.logoutButton}
                onClick={handleLogout}
                aria-label="Logout"
                title="Logout"
              >
                <LogOut size={18} strokeWidth={2} />
              </button>
            </div>
          ) : null}

          <nav className={styles.roleTabs} role="tablist" aria-label="Role switch">
            {visibleItems.map((r) => (
              <button
                key={r.key}
                type="button"
                className={`${styles.roleTab} ${activeRole === r.key ? styles.roleTabActive : ""}`}
                onClick={() => go(r.path)}
                disabled={!r.path || r.disabled}
<<<<<<< HEAD
                title={!r.path ? "No route available" : undefined}
=======
                title={!r.path ? "Route not available" : undefined}
>>>>>>> 756ed01 (feat/club&payment fix)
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