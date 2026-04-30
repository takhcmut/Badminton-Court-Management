import test from "node:test";
import assert from "node:assert/strict";

import {
  calculateBookingPriceSummary,
  getBookingDiscountPercent,
} from "../src/features/booking/utils/bookingPricing.js";

test("getBookingDiscountPercent maps eligible loyalty tiers", () => {
  assert.equal(
    getBookingDiscountPercent({ progress: { currentTier: { tier: "Active Player" } } }),
    5
  );
  assert.equal(
    getBookingDiscountPercent({ progress: { currentTier: { tier: "Starter" } } }),
    0
  );
});

test("calculateBookingPriceSummary applies discount before deposit", () => {
  assert.deepEqual(calculateBookingPriceSummary(140000, 5), {
    originalTotal: 140000,
    discountPercent: 5,
    discountAmount: 7000,
    discountedTotal: 133000,
    depositAmount: 66500,
  });
});
