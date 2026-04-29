export function getRatingDistributionPercent(count, total) {
  const safeCount = Math.max(0, Number(count || 0));
  const safeTotal = Math.max(0, Number(total || 0));
  if (!safeTotal) return 0;
  return Math.min(100, (safeCount / safeTotal) * 100);
}
