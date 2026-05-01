import test from "node:test";
import assert from "node:assert/strict";

import {
  formatEventDate,
  fromDatetimeLocal,
  toDatetimeLocal,
} from "../src/features/event/pages/eventViewUtils.js";
import { normalizeSubscription } from "../src/features/event/api/eventNotificationUtils.js";

test("event date helpers reject unsupported ancient years without throwing", () => {
  assert.equal(fromDatetimeLocal("0005-01-01T09:00"), "");
  assert.equal(toDatetimeLocal("0005-01-01T09:00:00.000Z"), "");
  assert.equal(formatEventDate("0005-01-01T09:00:00.000Z"), "Invalid date");
});

test("event notification normalization does not treat missing subscribed as true", () => {
  assert.equal(normalizeSubscription(null), null);
  assert.equal(normalizeSubscription({}), null);
  assert.equal(normalizeSubscription({ subscribed: null }).subscribed, false);
  assert.equal(normalizeSubscription({ subscribed: false }).subscribed, false);
  assert.equal(normalizeSubscription({ subscribed: true }).subscribed, true);
});
