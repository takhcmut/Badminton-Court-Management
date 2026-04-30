import test from "node:test";
import assert from "node:assert/strict";

import { getRatingDistributionPercent } from "../src/features/reviews/utils/ratingDistribution.js";
import { buildRatingSummaryRows } from "../src/features/reviews/utils/ratingSummaryRows.js";

test("rating distribution uses count divided by total reviews", () => {
  assert.equal(getRatingDistributionPercent(3, 12), 25);
  assert.equal(getRatingDistributionPercent(6, 12), 50);
});

test("rating distribution handles empty totals safely", () => {
  assert.equal(getRatingDistributionPercent(3, 0), 0);
  assert.equal(getRatingDistributionPercent(3, null), 0);
});

test("rating distribution clamps invalid counts", () => {
  assert.equal(getRatingDistributionPercent(-2, 10), 0);
  assert.equal(getRatingDistributionPercent(12, 10), 100);
});

test("rating summary rows expose proportional fill width styles for the rendered bar", () => {
  const rows = buildRatingSummaryRows({ 5: 1, 4: 2, 3: 0, 2: 1, 1: 0 }, 4);

  assert.deepEqual(
    rows.map((row) => [row.rating, row.fillStyle]),
    [
      [5, "25%"],
      [4, "50%"],
      [3, "0%"],
      [2, "25%"],
      [1, "0%"],
    ]
  );
});
