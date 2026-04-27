import test from "node:test";
import assert from "node:assert/strict";

import {
  canAccessClubWorkspace,
  canCreateClub,
  getPrimaryRoleLabel,
  hasAnyRole,
  normalizeRoles,
} from "../src/features/auth/utils/rolePermissions.js";
import { getDefaultRouteByRoles } from "../src/features/auth/utils/authStorage.js";

test("role labels are displayed in English", () => {
  assert.equal(getPrimaryRoleLabel(["OWNER"]), "Owner");
  assert.equal(getPrimaryRoleLabel(["OWNER_ADMIN"]), "Owner");
  assert.equal(getPrimaryRoleLabel(["STAFF"]), "Staff");
  assert.equal(getPrimaryRoleLabel(["ADMIN"]), "Admin");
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

test("owner is allowed by normal authenticated user route guards when included", () => {
  assert.equal(hasAnyRole(["OWNER"], ["ADMIN", "OWNER", "GUEST_PLAYER"]), true);
});

test("owner and admin default routes stay role appropriate", () => {
  assert.equal(getDefaultRouteByRoles(["OWNER"]), "/owner/courts");
  assert.equal(getDefaultRouteByRoles(["ADMIN"]), "/dashboard");
});
