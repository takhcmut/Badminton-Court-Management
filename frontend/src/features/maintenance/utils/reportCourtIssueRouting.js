function normalizePath(path) {
  const trimmed = typeof path === "string" ? path.trim() : "";
  return trimmed.startsWith("/") ? trimmed : "";
}

export function buildReportCourtIssuePath(courtId) {
  const safeCourtId = typeof courtId === "string" ? courtId.trim() : "";

  if (!safeCourtId) {
    return "/report-court-issue";
  }

  return `/report-court-issue?courtId=${encodeURIComponent(safeCourtId)}`;
}

export function resolveReportCourtIssueReturnTo({ returnTo, courtId } = {}) {
  const normalizedReturnTo = normalizePath(returnTo);

  if (
    normalizedReturnTo &&
    !normalizedReturnTo.startsWith("/report-court-issue")
  ) {
    return normalizedReturnTo;
  }

  const safeCourtId = typeof courtId === "string" ? courtId.trim() : "";
  return safeCourtId ? `/courts/${safeCourtId}` : "/courts";
}
