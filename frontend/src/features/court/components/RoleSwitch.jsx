import React from "react";
import styles from "../pages/CourtListPage.module.css";

const roles = [
  { key: "PLAYER", label: "Player" },
  { key: "OWNER", label: "Owner" },
  { key: "STAFF", label: "Staff" },
];

export function RoleSwitch({ value, onChange }) {
  return (
    <div className={styles.roleSwitch}>
      {roles.map((r) => (
        <button
          key={r.key}
          type="button"
          className={`${styles.roleBtn} ${value === r.key ? styles.roleBtnActive : ""}`}
          onClick={() => onChange(r.key)}
        >
          {r.label}
        </button>
      ))}
    </div>
  );
}
