import test from "node:test";
import assert from "node:assert/strict";

import {
  getCourtDetailLocationState,
} from "../src/features/court/pages/courtDetailLocationState.js";

test("getCourtDetailLocationState reuses a stable empty conflicted items array", () => {
  const first = getCourtDetailLocationState(null);
  const second = getCourtDetailLocationState({});

  assert.equal(first.conflictedItems.length, 0);
  assert.strictEqual(first.conflictedItems, second.conflictedItems);
});

test("getCourtDetailLocationState preserves provided conflicted items", () => {
  const conflictedItems = [{ requestedStartTime: "2026-04-15T10:00:00+07:00" }];
  const state = getCourtDetailLocationState({ conflictedItems });

  assert.strictEqual(state.conflictedItems, conflictedItems);
});
