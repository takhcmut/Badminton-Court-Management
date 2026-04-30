import test from "node:test";
import assert from "node:assert/strict";

import { canLoadMoreReviews } from "../src/features/reviews/utils/reviewPagination.js";

test("canLoadMoreReviews hides load more for fully loaded filtered results", () => {
  assert.equal(canLoadMoreReviews([{ id: 1 }, { id: 2 }], 2), false);
  assert.equal(canLoadMoreReviews([{ id: 1 }], 2), true);
});

test("canLoadMoreReviews handles empty or invalid totals safely", () => {
  assert.equal(canLoadMoreReviews([], 0), false);
  assert.equal(canLoadMoreReviews([{ id: 1 }], null), false);
});
