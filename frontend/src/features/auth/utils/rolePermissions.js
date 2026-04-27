export function normalizeRoles(roles = []) {
  if (!Array.isArray(roles)) return [];
  return roles.map((role) => {
    const normalized = String(role || "").trim().toUpperCase();
    return normalized === "OWNER_ADMIN" ? "OWNER" : normalized;
  }).filter(Boolean);
}

export function hasAnyRole(userRoles = [], allow = []) {
  const normalizedUserRoles = normalizeRoles(userRoles);
  const normalizedAllow = normalizeRoles(allow);
  return normalizedAllow.some((role) => normalizedUserRoles.includes(role));
}

export function isStaffRole(userRoles = []) {
  return normalizeRoles(userRoles).includes("STAFF");
}

export function isOwnerRole(userRoles = []) {
  return normalizeRoles(userRoles).includes("OWNER");
}

export function hasClubScopedRole(userRoles = []) {
  return hasAnyRole(userRoles, ["CLUB_LEADER", "CLUB_MEMBER"]);
}

export function canCreateClub(userRoles = []) {
  return hasAnyRole(userRoles, ["ADMIN", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]);
}

export function canAccessClubWorkspace(userRoles = []) {
  return hasAnyRole(userRoles, ["ADMIN", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]);
}

export function getPrimaryRoleLabel(roles = []) {
  const normalized = normalizeRoles(roles);

  if (normalized.includes("OWNER")) return "Owner / Chủ sân";
  if (normalized.includes("ADMIN")) return "Admin / QT";
  if (normalized.includes("STAFF")) return "Staff / Nhân viên";
  if (normalized.includes("CLUB_LEADER")) return "Admin CLB / Manager CLB";
  if (normalized.includes("CLUB_MEMBER")) return "Member CLB";
  if (normalized.includes("GUEST_PLAYER")) return "Player / Guest";

  return normalized[0] || "User";
}
