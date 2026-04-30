import test from "node:test";
import assert from "node:assert/strict";

import { formatReviewSessionMeta } from "../src/features/reviews/utils/reviewFormatting.js";

test("formatReviewSessionMeta converts ISO slot ranges to localized text", () => {
  const formatted = formatReviewSessionMeta(
    "2026-04-30T06:00:00Z - 2026-04-30T07:00:00Z"
  );

  assert.match(formatted, /30 Apr 2026/);
  assert.match(formatted, /13:00\s+-\s+14:00/);
  assert.doesNotMatch(formatted, /\d{4}-\d{2}-\d{2}T/);
});

test("formatReviewSessionMeta leaves already formatted metadata unchanged", () => {
  assert.equal(
    formatReviewSessionMeta("30 Apr 2026, 13:00 - 14:00"),
    "30 Apr 2026, 13:00 - 14:00"
  );
});
