export function canLoadMoreReviews(items, total) {
  const loaded = Array.isArray(items) ? items.length : 0;
  const safeTotal = Math.max(0, Number(total || 0));
  return loaded < safeTotal;
}
