import { useLocation, useNavigate } from "react-router-dom";
import styles from "./RoleSwitch.module.css";

const roles = [
  { key: "PLAYER", label: "Player", path: "/courts" },
  { key: "OWNER", label: "Owner", path: "/owner/courts" },
  { key: "STAFF", label: "Staff", path: null }, // chưa có route -> disabled
];

export function RoleSwitch({ value }) {
  const location = useLocation();

  const go = (path) => {
    if (!path) return;

    // Nếu đang ở đúng path rồi thì khỏi làm gì
    if (location.pathname === path) return;
    window.location.href = path;
  };

  return (
    <div className={styles.roleSwitch} role="tablist" aria-label="Role switch">
      {roles.map((r) => (
        <button
          key={r.key}
          type="button"
          className={`${styles.roleBtn} ${value === r.key ? styles.roleBtnActive : ""}`}
          onClick={() => go(r.path)}
          disabled={!r.path}
          title={!r.path ? "Chưa có route Staff" : undefined}
        >
          {r.label}
        </button>
      ))}
    </div>
  );
}
