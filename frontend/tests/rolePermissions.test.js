import test from "node:test";
import assert from "node:assert/strict";

import {
  canAccessClubWorkspace,
  canCreateClub,
  getPrimaryRoleLabel,
  normalizeRoles,
} from "../src/features/auth/utils/rolePermissions.js";

test("owner role displays as court owner, not owner admin", () => {
  assert.equal(getPrimaryRoleLabel(["OWNER"]), "Owner / Chủ sân");
  assert.equal(getPrimaryRoleLabel(["OWNER_ADMIN"]), "Owner / Chủ sân");
});

test("owner-only users cannot create or access club workspace actions", () => {
  assert.deepEqual(normalizeRoles(["owner_admin"]), ["OWNER"]);
  assert.equal(canCreateClub(["OWNER"]), false);
  assert.equal(canAccessClubWorkspace(["OWNER"]), false);
});

test("club-scoped and player roles can create clubs", () => {
  assert.equal(canCreateClub(["GUEST_PLAYER"]), true);
  assert.equal(canCreateClub(["CLUB_MEMBER"]), true);
  assert.equal(canCreateClub(["OWNER", "CLUB_MEMBER"]), true);
});
