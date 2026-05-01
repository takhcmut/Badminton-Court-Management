import test from "node:test";
import assert from "node:assert/strict";

import {
  buildReviewDetailRows,
  buildReviewPhotoItems,
  formatReviewSessionMeta,
} from "../src/features/reviews/utils/reviewFormatting.js";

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

test("buildReviewDetailRows keeps filled detailed ratings with player-facing labels", () => {
  assert.deepEqual(
    buildReviewDetailRows({
      courtQuality: 5,
      lighting: 4,
      cleanliness: 0,
      staffService: null,
      amenities: 3,
      valueForMoney: 2,
    }),
    [
      { key: "courtQuality", label: "Court quality", value: 5 },
      { key: "amenities", label: "Amenities", value: 3 },
      { key: "lighting", label: "Lighting", value: 4 },
      { key: "valueForMoney", label: "Value for money", value: 2 },
    ]
  );
});

test("buildReviewPhotoItems returns viewable image URLs and filters raw filenames", () => {
  assert.deepEqual(
    buildReviewPhotoItems(["/uploads/review.jpg", "https://cdn.example/review.png", "photo-only.jpg"]),
    [
      { url: "/uploads/review.jpg" },
      { url: "https://cdn.example/review.png" },
    ]
  );
});
