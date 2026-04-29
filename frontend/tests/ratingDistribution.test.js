import test from "node:test";
import assert from "node:assert/strict";

import { getRatingDistributionPercent } from "../src/features/reviews/utils/ratingDistribution.js";

test("rating distribution uses count divided by total reviews", () => {
  assert.equal(getRatingDistributionPercent(3, 12), 25);
  assert.equal(getRatingDistributionPercent(6, 12), 50);
});

test("rating distribution handles empty totals safely", () => {
  assert.equal(getRatingDistributionPercent(3, 0), 0);
  assert.equal(getRatingDistributionPercent(3, null), 0);
});
