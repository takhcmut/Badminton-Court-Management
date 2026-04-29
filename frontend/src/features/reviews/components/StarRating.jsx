import { Star } from "lucide-react";
import styles from "./ReviewModules.module.css";

export function StarRating({
  value = 0,
  onChange,
  size = "medium",
  readOnly = false,
  label = "Rating",
}) {
  const normalizedValue = Math.max(0, Math.min(5, Number(value || 0)));
  const sizeClass = size === "large" ? styles.starLarge : styles.starMedium;

  return (
    <div className={`${styles.starGroup} ${sizeClass}`} aria-label={`${label}: ${normalizedValue} out of 5`}>
      {[1, 2, 3, 4, 5].map((rating) => {
        const filled = rating <= normalizedValue;
        const className = `${readOnly ? styles.starStatic : styles.starButton} ${
          filled ? styles.starFilled : ""
        }`;

        if (readOnly) {
          return (
            <span key={rating} className={className} aria-hidden="true">
              <Star />
            </span>
          );
        }

        return (
          <button
            key={rating}
            type="button"
            className={className}
            onClick={() => onChange?.(rating)}
            aria-label={`${rating} star${rating === 1 ? "" : "s"}`}
          >
            <Star />
          </button>
        );
      })}
    </div>
  );
}
