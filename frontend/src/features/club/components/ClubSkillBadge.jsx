import styles from "./ClubSkillBadge.module.css";

export const SKILL_LEVEL_OPTIONS = [
  "All Levels",
  "Beginner",
  "Beginner-Intermediate",
  "Intermediate",
  "Advanced",
];

function toClassName(skillLevel) {
  const key = String(skillLevel || "").toLowerCase();

  if (key === "beginner") return styles.beginner;
  if (key === "beginner-intermediate") return styles.beginnerIntermediate;
  if (key === "intermediate") return styles.intermediate;
  if (key === "advanced") return styles.advanced;
  return styles.allLevels;
}

export function ClubSkillBadge({ skillLevel, className = "" }) {
  const label = skillLevel || "All Levels";

  return (
    <span className={`${styles.badge} ${toClassName(label)} ${className}`.trim()}>
      {label}
    </span>
  );
}
