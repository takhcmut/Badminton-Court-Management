import { getRatingDistributionPercent } from "./ratingDistribution.js";

export function buildRatingSummaryRows(distribution = {}, totalReviews = 0) {
  const total = Number(totalReviews || 0);
  return [5, 4, 3, 2, 1].map((rating) => {
    const count = Number(distribution?.[rating] || 0);
    const percent = getRatingDistributionPercent(count, total);
    return {
      rating,
      count,
      percent,
      fillStyle: `${percent}%`,
    };
  });
}
