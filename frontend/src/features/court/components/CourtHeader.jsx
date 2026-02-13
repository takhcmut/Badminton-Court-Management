import { useLocation, useNavigate } from "react-router-dom";
import styles from "./CourtHeader.module.css";

const roles = [
  { key: "PLAYER", label: "Player", path: "/courts" },
  { key: "OWNER", label: "Owner", path: "/owner/courts" },
  { key: "STAFF", label: "Staff", path: null }, // chưa có route -> disabled
];

function inferActiveRole(pathname) {
  const match = roles.find((r) => {
    if (!r.path) return false;
    return pathname === r.path || pathname.startsWith(`${r.path}/`);
  });
  return match?.key ?? "PLAYER";
}

export function CourtHeader({ value }) {
  const location = useLocation();
  const navigate = useNavigate();

  const activeRole = value ?? inferActiveRole(location.pathname);

  const go = (path) => {
    if (!path) return;

    // nếu đang đúng path rồi thì khỏi làm gì
    if (location.pathname === path) return;

    // SPA navigation
    navigate(path);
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

        <nav className={styles.roleTabs} role="tablist" aria-label="Role switch">
          {roles.map((r) => (
            <button
              key={r.key}
              type="button"
              className={`${styles.roleTab} ${
                activeRole === r.key ? styles.roleTabActive : ""
              }`}
              onClick={() => go(r.path)}
              disabled={!r.path}
              title={!r.path ? "Chưa có route Staff" : undefined}
            >
              {r.label}
            </button>
          ))}
        </nav>
      </div>
    </header>
  );
}
